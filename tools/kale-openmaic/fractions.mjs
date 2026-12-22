// Only the reviewed Spanish templates are supported. Keep arithmetic exact.
function fraction(text) {
  if (!/^\d+\/[1-9]\d*$/.test(text)) throw new Error('Invalid fraction');
  return text.split('/').map(BigInt);
}

function check(q, predicate, explanation) {
  const matches = q.options.filter(o => predicate(o.label));
  if (matches.length !== 1 || matches[0].value !== q.answer[0])
    throw new Error('Invalid fraction answer: ' + q.id);
  if (q.analysis !== explanation(matches[0].label))
    throw new Error('Inconsistent fraction explanation: ' + q.id);
}

export function verifyFractions(questions) {
  const [half, scale, reason] = ['q1', 'q2', 'q3'].map(id => questions.find(q => q.id === id));
  if (questions.length !== 3 || half?.question !== '¿Cuál representa la misma cantidad que 1/2?' ||
      reason?.question !== '¿Por qué 3/6 y 1/2 son equivalentes?')
    throw new Error('Unsupported fraction template');

  check(half, label => {
    const [n, d] = fraction(label);
    return 2n * n === d;
  }, label => label + ' equivale a 1/2 porque ambos números se obtienen multiplicando por ' +
    fraction(label)[0] + '.');

  const parts = /^Si multiplicas el numerador y el denominador de (\d+\/[1-9]\d*) por ([1-9]\d*), ¿qué obtienes\?$/.exec(scale?.question);
  if (!parts) throw new Error('Unsupported fraction template');
  const [n, d] = fraction(parts[1]);
  const k = BigInt(parts[2]);
  check(scale, label => {
    const [a, b] = fraction(label);
    return a === n * k && b === d * k;
  }, () => n + ' × ' + k + ' = ' + (n * k) + ' y ' + d + ' × ' + k + ' = ' +
    (d * k) + '. La cantidad representada se conserva.');

  check(reason, label => {
    if (label === 'Ambas representan la mitad del todo') return true;
    if (label === 'Tienen los mismos números' || label === 'Sus denominadores son iguales') return false;
    throw new Error('Unreviewed fraction explanation');
  }, () => 'Tres de seis partes iguales forman exactamente la mitad.');
}
