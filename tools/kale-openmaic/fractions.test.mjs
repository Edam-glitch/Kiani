import {readFileSync} from 'node:fs';
import assert from 'node:assert/strict';
import test from 'node:test';
const source = JSON.parse(readFileSync(new URL('./fractions.scene.json',import.meta.url),'utf8'));
const questions = source.scene.content.questions;
function verify(q, predicate) {
  const correct = q.options.filter(o => predicate(o.label));
  assert.equal(correct.length, 1, 'Se requiere una única respuesta válida');
  assert.deepEqual(q.answer, [correct[0].value]);
}
function half(label) {
  assert.match(label,/^\d+\/[1-9]\d*$/);
  const [n,d] = label.split('/').map(BigInt);
  return 2n * n === d;
}
test('q1 mide equivalencia a la mitad con independencia del orden',()=>{
  const q = questions.find(q=>q.id==='q1');
  verify(q,half);
  verify({...q,options:[...q.options].reverse()},half);
});
test('q2 aplica el factor tres en ambos términos y q3 explica la mitad',()=>{
  verify(questions.find(q=>q.id==='q2'), s=>s===(2*3)+'/'+(3*3));
  verify(questions.find(q=>q.id==='q3'), s=>s==='Ambas representan la mitad del todo');
});
test('el control detecta doble acierto, denominador nulo y clave equivocada',()=>{
  const q = questions.find(q=>q.id==='q1');
  for (const label of ['4/8','1/0']) {
    assert.throws(()=>verify({...q,options:[...q.options,{value:'X',label}]},half));
  }
  assert.throws(()=>verify({...q,answer:['X']},half));
});
