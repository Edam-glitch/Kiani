import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import test from 'node:test';
import { compileLesson } from './compile.mjs';

const source = () => JSON.parse(readFileSync(new URL('./equations.scene.json', import.meta.url), 'utf8'));

test('las claves se comprueban por valor incluso tras reordenar las opciones', () => {
  const lesson = source();
  for (const q of lesson.scene.content.questions) q.options.reverse();
  assert.doesNotThrow(() => compileLesson(lesson));
  for (const q of lesson.scene.content.questions) {
    const original = q.answer;
    q.answer = [q.options.find(o => o.value !== original[0]).value];
    assert.throws(() => compileLesson(lesson), /Invalid equation answer/);
    q.answer = original;
  }
});

test('la sustitución exacta detecta dos soluciones equivalentes y admite coma decimal', () => {
  const lesson = source();
  const q = lesson.scene.content.questions[1];
  q.options[0].label = '5,00';
  assert.throws(() => compileLesson(lesson), /Invalid equation answer/);
  q.options[0].label = '3,5';
  q.question = q.question.replace('17', '11');
  q.answer = ['A'];
  assert.doesNotThrow(() => compileLesson(lesson));
});

test('rechaza datos incompatibles con el despeje o con el envío único', () => {
  for (const [i, from, to] of [[0, '+ 5', '+ 6'], [2, '22', '26'], [2, 'cuesta 9', 'cuesta 11']]) {
    const lesson = source();
    const q = lesson.scene.content.questions[i];
    q.question = q.question.replace(from, to);
    assert.throws(() => compileLesson(lesson), /Invalid equation answer/);
  }
});
