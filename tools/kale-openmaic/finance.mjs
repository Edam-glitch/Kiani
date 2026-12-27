// Exact integer amounts, restricted to the reviewed Spanish lesson templates.
function amounts(text, pattern) {
  const match = pattern.exec(text);
  if (!match) throw new Error('Unsupported finance template');
  return match.slice(1).map(BigInt);
}

function check(q, valid, explanation) {
  const choices = q.options.filter(o => valid(o.label));
  if (choices.length !== 1 || choices[0].value !== q.answer[0])
    throw new Error('Invalid finance answer: ' + q.id);
  if (q.analysis !== explanation) throw new Error('Invalid finance explanation: ' + q.id);
}

function savings(first, second, third) {
  const [cost, saved] = amounts(first.question, /^Para comprar herramientas de (\d+) ya guardaste (\d+)\. ¿Cuánto te falta\?$/);
  const gap = cost - saved;
  check(first, s => amounts(s, /^(\d+)$/)[0] === gap,
    'Resta los ' + saved + ' que ya tienes de los ' + cost + ' que cuestan las herramientas. Faltan ' + gap + '.');

  const [remaining, cap] = amounts(second.question, /^Te faltan (\d+)\. Si guardas hasta ([1-9]\d*) al final de cada semana, sin intereses, ¿cuál es el plazo mínimo\?$/);
  const weeks = (gap + cap - 1n) / cap;
  if (remaining !== gap || weeks !== 5n) throw new Error('Inconsistent savings timeline');
  check(second, s => amounts(s, /^(\d+) semanas$/)[0] === weeks,
    'Cuatro aportes de ' + cap + ' suman ' + (4n * cap) + '. Necesitas una quinta semana para guardar los ' + (gap - 4n * cap) + ' que faltan.');

  const [goal, limit] = amounts(third.question, /^Te faltan (\d+) y quedan tres semanas\. Un gasto necesario reduce tu aporte máximo a ([1-9]\d*) por semana\. Sin intereses ni préstamos, ¿qué ajuste te permite llegar a la meta\?$/);
  if (goal <= 4n * limit || goal > 5n * limit) throw new Error('Inconsistent savings adjustment');
  check(third, s => {
    if (s === 'Ampliar el plazo a cinco semanas') return true;
    const [payment] = amounts(s, s.startsWith('Mantener') ?
      /^Mantener tres semanas y aportar (\d+) cada semana$/ : /^Aportar (\d+) por semana durante tres semanas$/);
    return payment <= limit && payment * 3n >= goal;
  }, 'En tres semanas solo reunirías ' + (3n * limit) + '. En cuatro llegarías a ' + (4n * limit) +
    ' y en la quinta podrías aportar los ' + (goal - 4n * limit) + ' restantes sin descuidar el gasto necesario.');
}

function budget(first, second, third) {
  const [salary] = amounts(first.question, /^Recibes (\d+) de salario y tienes un límite de crédito de \d+\. ¿Cuánto puedes contar como ingreso del mes\?$/);
  check(first, s => amounts(s, /^(\d+)$/)[0] === salary,
    'El salario aporta ' + salary + '. Usar la tarjeta crea una deuda y no aumenta tu ingreso.');

  const [income, expenses, reserve] = amounts(second.question, /^Con ingresos de (\d+), gastos de (\d+) y una reserva de (\d+), ¿cuánto queda para otros gastos\?$/);
  const available = income - expenses - reserve;
  if (salary !== income) throw new Error('Inconsistent budget income');
  check(second, s => amounts(s, /^(\d+)$/)[0] === available,
    'Tras pagar ' + expenses + ' quedan ' + (income - expenses) + '. Al separar ' + reserve + ' para la reserva quedan ' + available + ' disponibles.');

  const [cash, purchase, extra] = amounts(third.question, /^Tienes (\d+) disponibles y planeas una compra de (\d+)\. Aparece un gasto necesario de (\d+)\. ¿Qué ajuste evita endeudarte y mantiene intacta la reserva\?$/);
  const balance = cash - extra;
  const cut = purchase - balance;
  if (cash !== available || balance < 0n || cut <= 0n) throw new Error('Inconsistent budget adjustment');
  if (!third.options.some(o => o.label === 'Reducir la compra a ' + balance)) throw new Error('Missing budget adjustment');
  check(third, s => {
    if (s.startsWith('Reducir')) return amounts(s, /^Reducir la compra a (\d+)$/)[0] <= balance;
    if (s === 'Comprar por ' + purchase + ' y pedir prestados ' + cut || s === 'Sacar ' + cut + ' de la reserva') return false;
    throw new Error('Unsupported budget option');
  }, 'Después de cubrir los ' + extra + ' quedan ' + balance + '. Al reducir la compra en ' + cut +
    ' se cubren ambos gastos sin usar crédito ni tocar la reserva.');
}

export function verifyFinance(id, questions) {
  const ordered = ['q1', 'q2', 'q3'].map(key => questions.find(q => q.id === key));
  if (questions.length !== 3 || ordered.includes(undefined)) throw new Error('Incomplete finance lesson');
  (id === 'savings' ? savings : budget)(...ordered);
}

// The interactive exercise moves 50 from spending to the emergency reserve.
export function budgetConstants(example) {
  const [income, rent, food, travel, expenses, remaining, reserve, available] = amounts(example,
    /^Este mes recibes (\d+)\. Destinas (\d+) a vivienda, (\d+) a comida y (\d+) a transporte\. Tras cubrir esos (\d+) quedan (\d+)\. Si apartas (\d+) para imprevistos, puedes gastar hasta (\d+) sin tocar la reserva\.$/);
  if (income > 2147483647n || rent + food + travel !== expenses ||
      income - expenses !== remaining || remaining - reserve !== available ||
      reserve === 0n || available < 50n) throw new Error('Invalid budget example');
  return [
    '    const val income = ' + income,
    '    const val expenses = ' + expenses,
    '    const val initialReserve = ' + reserve,
  ];
}

export function savingsConstants(example) {
  const [goal, initial, gap, weekly, fourWeeks, final] = amounts(example,
    /^Necesitas (\d+) para reparar una bicicleta y ya tienes (\d+)\. Faltan (\d+)\. Si puedes apartar hasta (\d+) por semana, en cuatro semanas reunirás (\d+) más\. En la quinta semana basta con aportar los (\d+) restantes\. El cálculo supone que el precio se mantiene y que el ahorro no genera intereses\.$/);
  if (goal > 2147483647n || initial + gap !== goal || weekly * 4n !== fourWeeks ||
      fourWeeks + final !== gap || final === 0n || final > weekly)
    throw new Error('Invalid savings example');
  const balances = Array.from({ length: 5 }, (_, i) => initial + BigInt(i) * weekly);
  return ['    val balances = listOf(' + [...balances, goal].join(', ') + ')'];
}
