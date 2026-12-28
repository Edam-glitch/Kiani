import { reviewHints } from './review-hints.mjs';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import test from 'node:test';
import { compileLesson } from './compile.mjs';
import { validateScene } from '@openmaic/dsl';

const source = (id = 'fractions') => JSON.parse(readFileSync(new URL('./' + id + '.scene.json', import.meta.url), 'utf8'));

test('actual upstream validation and native Kotlin compilation of the reviewed lesson', () => {
  const original = source();
  assert.deepEqual(validateScene(original.scene), { valid: true });
  const kotlin = compileLesson(original);
  assert.match(kotlin, /OfflineLearningLibrary\.Question/);
  assert.match(kotlin, /listOf\("1\/4", "2\/4", "3\/4", "2\/3"\), 1,/);
  assert.equal(compileLesson(original), kotlin);
});
test('bridge rejects actions, third-party points and open answers even when structurally valid', () => {
  for (const mutate of [
    d => { d.scene.actions = []; },
    d => { d.scene.content.questions[0].points = 1000; },
    d => { d.scene.content.questions[0].type = 'short_answer'; },
    d => { d.scene.content.questions[0].answer = ['A', 'B']; }
  ]) {
    const d = source();
    mutate(d);
    assert.throws(() => compileLesson(d));
  }
});
test('bridge rejects untrusted text, unknown and duplicate choices, and unreviewed IDs', () => {
  for (const mutate of [
    d => { d.scene.content.questions[0].question = '<script>bad</script>'; },
    d => { d.example = 'Consulta https://example.test'; },
    d => { d.scene.content.questions[0].answer = ['Z']; },
    d => { d.scene.content.questions[0].options[1].value = 'A'; },
    d => { d.card.id = 'other'; d.scene.stageId = 'other'; }
  ]) {
    const d = source();
    mutate(d);
    assert.throws(() => compileLesson(d));
  }
});

test('equivalent Spanish labels cannot represent different answers', () => {
  for (const label of ['FRACCIO\u0301N propia', 'Fracción\u00a0propia', 'Fracción  propia']) {
    const d = source();
    const options = d.scene.content.questions[0].options;
    options[0].label = 'Fracción propia';
    options[1].label = label;
    assert.throws(() => compileLesson(d), /Duplicate option/);
  }
});

test('mathematical exponents remain distinct from regular digits', () => {
  const d = source('citizenship');
  const options = d.scene.content.questions[0].options;
  options[0].label = '10²';
  options[1].label = '102';
  assert.match(compileLesson(d), /"10²", "102"/);
});

for (const id of ['main-idea', 'ecosystem', 'water_cycle']) {
  test(id + ' preserves reading context only for the two text-dependent questions', () => {
    const lesson = JSON.parse(readFileSync(new URL('./' + id + '.scene.json', import.meta.url), 'utf8'));
    const generated = compileLesson(lesson);
    const questions = generated.split('OfflineLearningLibrary.Question(').slice(1);
    assert.deepEqual(questions.map(q => q.includes('passage = ' + JSON.stringify(lesson.passage))), [true, true, false]);
    assert.throws(() => compileLesson({...lesson, passage: 'Otro texto'}), /Missing passage/);
    assert.throws(() => compileLesson({...lesson, passage: '<script>'}), /plain text/);
    lesson.scene.content.questions.reverse();
    assert.throws(() => compileLesson(lesson), /question order/);
  });
}

test('a recall hint cannot repeat the question with cosmetic changes', () => {
  const original = source();
  const question = '¿Qué significa x²?';
  for (const hint of [question.toUpperCase(), question.normalize('NFD'), '¿Qué  significa x²?']) {
    assert.throws(() => compileLesson({ ...original, recall: { question, hint } }), /Invalid recall prompt/);
  }
});

test('recall belongs to the generated card and accepts bounded plain text only', () => {
  const original = source();
  const kotlin = compileLesson(original);
  assert.ok(kotlin.includes('LessonRecall(' + JSON.stringify(original.recall.question) +
    ', ' + JSON.stringify(original.recall.hint) + ')'));
  for (const recall of [undefined, {}, { ...original.recall, hint: '<script>' },
    { ...original.recall, hint: 'a'.repeat(321) }, { ...original.recall, question: 'Sin pregunta' },
    { ...original.recall, hint: original.recall.question }, { ...original.recall, points: 1 }]) {
    assert.throws(() => compileLesson({ ...original, recall }));
  }
});

test('different identifiers cannot give repeated prompts extra weight', () => {
  const lesson = source('citizenship');
  const [first, second] = lesson.scene.content.questions;
  first.question = '¿Qué fracción representa la parte sombreada?';
  second.question = '¿QUE\u0301\u00a0FRACCIÓN  representa la parte sombreada?';
  assert.throws(() => compileLesson(lesson), /Duplicate question text/);
  first.question = '¿Cuánto es 10²?';
  second.question = '¿Cuánto es 102?';
  assert.doesNotThrow(() => compileLesson(lesson));
});

test('invisible formatting cannot disguise repeated choices or reorder feedback', () => {
  for (const mark of ['\u200b', '\u202e', '\u00ad', '\u0085', '\ufe0f']) {
    const lesson = source();
    const question = lesson.scene.content.questions[0];
    question.options[1].label = '1' + mark + '/4';
    assert.throws(() => compileLesson(lesson), /plain text/);
    question.options[1].label = '2/4';
    question.analysis = 'Compara ' + mark + 'las partes.';
    assert.throws(() => compileLesson(lesson), /plain text/);
  }
});

test('una pregunta nueva requiere una pista de repaso revisada', () => {
  const lesson = source('citizenship');
  lesson.scene.content.questions[0].id = 'q4';
  assert.throws(() => compileLesson(lesson), /review hint/);
});

test('la ilustración nativa de mitades y cuartos corresponde al ejemplo revisado', () => {
  assert.equal(source('fractions').example,
    'Una arepa dividida en dos partes iguales: comer una mitad equivale a comer dos de cuatro partes iguales de esa misma arepa.');
});

test('la cadena interactiva corresponde al pasaje revisado del jardín', () => {
  assert.equal(source('ecosystem').passage,
    'En un jardín, una planta recibe luz solar. Una oruga come sus hojas y un ave se alimenta de la oruga.');
});

test('la actividad de lectura distingue citas de acciones no documentadas', () => {
  const passage = source('main-idea').passage.toLowerCase();
  for (const action of ['organizaron una jornada de limpieza', 'recogieron residuos', 'cuidaron las zonas verdes'])
    assert.ok(passage.includes(action));
  assert.ok(!passage.includes('herramientas'));
});

test('las decisiones guiadas mantienen el orden de los ejemplos revisados', () => {
  assert.match(source('citizenship').example, /propuestas por escrito.*horarios posibles y sus costos.*un mes.*asistencia/);
  assert.match(source('digital_safety').example, /marcador habitual.*canal oficial.*confirma el engaño.*reportar fraude.*bloquea/);
});

test('las rutas y la alerta eléctrica mantienen los datos de sus escenas', () => {
  assert.match(source('problem_solving').example, /antes de las nueve puedes gastar hasta 8\. Una ruta de 6 llega a las ocho y media y otra de 7 llega a las ocho y cincuenta/);
  assert.match(source('first_aid').example, /cable caído.*zona segura.*emergencias.*calle.*referencia.*mantengan lejos/);
});

test('review guidance must differ from the question, solution and every option', () => {
  for (const field of ['question', 'analysis', 'correct', 'distractor']) {
    const lesson = source('water_cycle');
    const q = lesson.scene.content.questions[0];
    const repeated = reviewHints.get(lesson.card.id)[q.id].toUpperCase().replaceAll(' ', '  ');
    if (field === 'question' || field === 'analysis') q[field] = repeated;
    else q.options.find(o => (o.value === q.answer[0]) === (field === 'correct')).label = repeated;
    assert.throws(() => compileLesson(lesson), /Repeated review hint/, field);
  }
});

test('each missed question has its own review guidance within the lesson', () => {
  const lesson = source('water_cycle');
  const [first, second] = lesson.scene.content.questions;
  const hints = reviewHints.get(lesson.card.id);
  const duplicate = hints[first.id].toUpperCase().replaceAll(' ', '  ');
  reviewHints.set(lesson.card.id, { ...hints, [second.id]: duplicate });
  try {
    assert.throws(() => compileLesson(lesson), /Duplicate review hint/);
  } finally {
    reviewHints.set(lesson.card.id, hints);
  }
});

test('a reviewed challenge cannot disappear while its hint remains', () => {
  const lesson = source('citizenship');
  const removed = lesson.scene.content.questions.pop();
  assert.throws(() => compileLesson(lesson), /Missing reviewed question/);
  lesson.scene.content.questions.unshift(removed);
  assert.doesNotThrow(() => compileLesson(lesson));
});

test('feedback must explain more than a repeated prompt or choice', () => {
  const lesson = source('citizenship');
  const q = lesson.scene.content.questions[0];
  for (const text of [q.question, ...q.options.map(option => option.label)]) {
    q.analysis = text.toUpperCase().replaceAll(' ', '  ');
    assert.throws(() => compileLesson(lesson), /Missing explanation/);
  }
});

test('different challenges cannot silently reuse the same explanation', () => {
  const lesson = source('ecosystem');
  const [first, second] = lesson.scene.content.questions;
  second.analysis = first.analysis.toUpperCase().replaceAll(' ', '  ');
  assert.throws(() => compileLesson(lesson), /Duplicate explanation/);
});

test('saved review indices survive every three-question authoring order', () => {
  for (const id of reviewHints.keys()) {
    const lesson = source(id);
    const original = compileLesson(lesson);
    const questions = lesson.scene.content.questions;
    assert.equal(questions.length, 3, id);
    const [a, b, c] = questions;
    for (const order of [[a,c,b], [b,a,c], [b,c,a], [c,a,b], [c,b,a]]) {
      lesson.scene.content.questions = order;
      const context = id + ' ' + order.map(q => q.id).join(',');
      if (lesson.passage) {
        assert.throws(() => compileLesson(lesson), /question order/, context);
      } else {
        assert.equal(compileLesson(lesson), original, context);
      }
    }
  }
});

test('even a matching hint cannot authorize a gap or ambiguous review index', () => {
  const topic = 'citizenship';
  const original = reviewHints.get(topic);
  const { q2, ...remaining } = original;
  try {
    for (const id of ['q4', 'q0', 'q02', 'q6']) {
      const lesson = source(topic);
      lesson.scene.content.questions[1].id = id;
      reviewHints.set(topic, { ...remaining, [id]: q2 });
      const expected = id === 'q4' ? /Non-contiguous review indices/ : /Unsupported review index/;
      assert.throws(() => compileLesson(lesson), expected, id);
    }
  } finally {
    reviewHints.set(topic, original);
  }
});

test('narrated text rejects line separators and unpaired surrogates but accepts complete symbols', () => {
  const lesson = source('citizenship');
  for (const mark of ['\u2028', '\u2029', '\ud800', '\udfff']) {
    lesson.recall.hint = 'Escucha' + mark + 'a ambas partes.';
    assert.throws(() => compileLesson(lesson), /plain text/);
  }
  lesson.recall.hint = '💬 Escucha a ambas partes.';
  assert.ok(compileLesson(lesson).includes(lesson.recall.hint));
});
