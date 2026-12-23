import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import test from 'node:test';
import { compileLesson } from './compile.mjs';

const source = id => JSON.parse(readFileSync(new URL('./' + id + '.scene.json', import.meta.url), 'utf8'));

for (const id of ['savings', 'budget']) {
  test(id + ' valida cada clave y explicación sin depender del orden de opciones', () => {
    for (const index of [0, 1, 2]) {
      const lesson = source(id);
      const q = lesson.scene.content.questions[index];
      q.options.reverse();
      assert.doesNotThrow(() => compileLesson(lesson));
      const key = q.answer;
      q.answer = [q.options.find(o => o.value !== key[0]).value];
      assert.throws(() => compileLesson(lesson), /Invalid finance answer/);
      q.answer = key;
      q.analysis = q.analysis.replace(/\d+/, '999');
      assert.throws(() => compileLesson(lesson), /Invalid finance explanation/);
    }
  });
}

test('el plazo mínimo incluye una quinta semana aunque el último aporte sea parcial', () => {
  const lesson = source('savings');
  const q = lesson.scene.content.questions[1];
  q.question = q.question.replace('175', '176');
  assert.throws(() => compileLesson(lesson), /timeline/);
  q.question = q.question.replace('176', '175').replace('40', '35');
  q.analysis = 'Cuatro aportes de 35 suman 140. Necesitas una quinta semana para guardar los 35 que faltan.';
  assert.doesNotThrow(() => compileLesson(lesson));
  q.question = q.question.replace('35', '44');
  assert.throws(() => compileLesson(lesson), /timeline/);
});

test('rechaza saldos discontinuos y dos compras asequibles', () => {
  const lesson = source('budget');
  const q = lesson.scene.content.questions[2];
  q.question = q.question.replace('130', '140');
  assert.throws(() => compileLesson(lesson), /budget adjustment/);
  q.question = q.question.replace('140', '130');
  q.options[0].label = 'Reducir la compra a 80';
  assert.throws(() => compileLesson(lesson), /Invalid finance answer/);
});
