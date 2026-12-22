// Reviewed Spanish templates only. A new phrasing requires a matching check.
function parse(text, pattern) {
  const match = pattern.exec(text);
  if (!match) throw new Error('Unsupported equation template');
  return match.slice(1);
}

function isolatesTerm(prompt) {
  const [a, offset, rhs, target] = parse(prompt,
    /^En ([1-9]\d*)x \+ (\d+) = (\d+), ¿qué operación deja solo ([1-9]\d*)x a la izquierda\?$/);
  if (a !== target) throw new Error('Inconsistent target term');
  return label => {
    const [verb, amount, side] = parse(label, /^(Sumar|Restar) (\d+) (a ambos lados|solo a la izquierda)$/);
    const delta = BigInt(amount) * (verb === 'Sumar' ? 1n : -1n);
    const right = BigInt(rhs) + (side === 'a ambos lados' ? delta : 0n);
    return BigInt(offset) + delta === 0n && right === BigInt(rhs) - BigInt(offset);
  };
}

function satisfiesEquation(prompt) {
  const [a, offset, rhs] = parse(prompt, /^¿Qué valor de x satisface ([1-9]\d*)x - (\d+) = (\d+)\?$/);
  return label => {
    const [whole, fraction = ''] = parse(label, /^(-?\d+)(?:,(\d+))?$/);
    const scale = 10n ** BigInt(fraction.length);
    return BigInt(a) * BigInt(whole + fraction) === (BigInt(rhs) + BigInt(offset)) * scale;
  };
}

function accountsForShipping(prompt) {
  const [fee, total, price] = parse(prompt,
    /^Dos cuadernos del mismo precio y un envío de (\d+) cuestan (\d+)\. ¿Qué cálculo confirma que cada cuaderno cuesta (\d+)\?$/).map(BigInt);
  return label => {
    const [count = '1', open, unit, shipping, close, result] = parse(label,
      /^(?:(\d+) × )?(\(?)(\d+) \+ (\d+)(\)?) = (\d+)$/);
    if (!!open !== !!close) throw new Error('Unbalanced parentheses');
    const sum = BigInt(count) * BigInt(unit) + (open ? BigInt(count) : 1n) * BigInt(shipping);
    return BigInt(count) === 2n && !open && BigInt(unit) === price &&
      BigInt(shipping) === fee && sum === total && BigInt(result) === total;
  };
}

export function verifyEquations(questions) {
  const rules = [isolatesTerm, satisfiesEquation, accountsForShipping];
  if (questions.length !== rules.length) throw new Error('Incomplete equation coverage');
  rules.forEach((rule, i) => {
    const q = questions.find(item => item.id === 'q' + (i + 1));
    if (!q) throw new Error('Missing equation question');
    const valid = rule(q.question);
    const matches = q.options.filter(option => valid(option.label));
    if (matches.length !== 1 || matches[0].value !== q.answer[0])
      throw new Error('Invalid equation answer: ' + q.id);
  });
}
