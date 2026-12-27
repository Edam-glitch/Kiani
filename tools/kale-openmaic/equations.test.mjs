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
  assert.throws(() => compileLesson(lesson), /Inconsistent equation explanation/);
  q.analysis = 'Suma 3 a ambos lados y obtienes 4x = 14. Divide entre 4. Al sustituir, 4 × 3,5 - 3 = 11.';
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

test('rechaza pasos incorrectos aunque la opción marcada sea válida', () => {
  for (const [index, step, mistake] of [
    [0, '2x = 12', '2x = 22'],
    [1, '4x = 20', '4x = 14'],
    [1, 'Divide entre 4', 'Divide entre 3'],
    [1, '4 × 5', '4 × 3,5'],
    [2, 'cuestan 18', 'cuestan 22'],
    [2, 'suman 22', 'suman 26']
  ]) {
    const lesson = source();
    const q = lesson.scene.content.questions[index];
    q.analysis = q.analysis.replace(step, mistake);
    assert.throws(() => compileLesson(lesson), /Inconsistent equation explanation/);
  }
});

test('el ejemplo de entradas conserva la igualdad en cada paso', () => {
  const lesson = source();
  assert.ok(compileLesson(lesson).includes('const val ticketTotal = 30'));
  for (const [from, to] of [['24', '21'], ['8', '9'], ['30', '33'], ['Resta 6', 'Resta 5']]) {
    assert.throws(() => compileLesson({...lesson, example: lesson.example.replaceAll(from, to)}),
      /ticket equation|equation template/);
  }
});
