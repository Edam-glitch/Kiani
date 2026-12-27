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

test('el gráfico sigue los importes de una narración revisada', () => {
  const lesson = source('budget');
  lesson.example = lesson.example.replace('900', '950').replace('680', '690')
    .replace('400', '410').replace('220', '260').replace('70', '80').replace('150', '180');
  const result = compileLesson(lesson);
  for (const field of ['income = 950', 'expenses = 690', 'initialReserve = 80'])
    assert.ok(result.includes('const val ' + field));
});

test('rechaza totales incoherentes y reservas que dejarían saldo negativo', () => {
  for (const value of ['400', '680', '220', '150']) {
    const lesson = source('budget');
    lesson.example = lesson.example.replace(value, '1');
    assert.throws(() => compileLesson(lesson), /Invalid budget example/);
  }
  const lesson = source('budget');
  lesson.example = lesson.example.replace('70', '180').replace('150', '40');
  assert.throws(() => compileLesson(lesson), /Invalid budget example/);
});

test('el ahorro semanal termina con el aporte exacto de la quinta semana', () => {
  const lesson = source('savings');
  assert.ok(compileLesson(lesson).includes('listOf(70, 100, 130, 160, 190, 200)'));
  lesson.example = lesson.example.replace('200', '210').replace('130', '140').replace('10 restantes', '20 restantes');
  assert.ok(compileLesson(lesson).includes('listOf(70, 100, 130, 160, 190, 210)'));
});

test('rechaza saldos incoherentes y aportes finales fuera del límite', () => {
  for (const final of [0, 31]) {
    const lesson = source('savings');
    lesson.example = lesson.example.replace('200', String(190 + final)).replace('130', String(120 + final))
      .replace('10 restantes', final + ' restantes');
    assert.throws(() => compileLesson(lesson), /Invalid savings example/);
  }
  const lesson = source('savings');
  lesson.example = lesson.example.replace('120', '121');
  assert.throws(() => compileLesson(lesson), /Invalid savings example/);
});
