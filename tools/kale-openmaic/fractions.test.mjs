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

import { compileLesson } from './compile.mjs';

test('el compilador rechaza claves y explicaciones incoherentes en cada reto', () => {
  for (const index of [0, 1, 2]) {
    const lesson = structuredClone(source);
    const q = lesson.scene.content.questions[index];
    q.options.reverse();
    assert.doesNotThrow(() => compileLesson(lesson));
    const key = q.answer;
    q.answer = [q.options.find(o => o.value !== key[0]).value];
    assert.throws(() => compileLesson(lesson), /Invalid fraction answer/);
    q.answer = key;
    q.analysis = 'El resultado es cero.';
    assert.throws(() => compileLesson(lesson), /Inconsistent fraction explanation/);
  }
});

test('el compilador detecta duplicados aritméticos, divisores nulos y factores cambiados', () => {
  const lesson = structuredClone(source);
  const [half, scale] = lesson.scene.content.questions;
  half.options[0].label = '4/8';
  assert.throws(() => compileLesson(lesson), /Invalid fraction answer/);
  half.options[0].label = '1/0';
  assert.throws(() => compileLesson(lesson), /Invalid fraction/);
  half.options[0].label = '1/4';
  scale.question = scale.question.replace('por 3', 'por 4');
  assert.throws(() => compileLesson(lesson), /Invalid fraction answer/);
  scale.options[3].label = '8/12';
  assert.throws(() => compileLesson(lesson), /Inconsistent fraction explanation/);
  scale.analysis = '2 × 4 = 8 y 3 × 4 = 12. La cantidad representada se conserva.';
  assert.doesNotThrow(() => compileLesson(lesson));
});
