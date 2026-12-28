import { reviewHints } from './review-hints.mjs';
import { budgetConstants, savingsConstants, verifyFinance } from './finance.mjs';
import { verifyFractions } from './fractions.mjs';
import { ticketConstants, verifyEquations } from './equations.mjs';
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { validateScene } from '@openmaic/dsl';

const fail = (message) => { throw new Error(message); };
function exactKeys(value, keys, what) {
  if (!value || typeof value !== 'object' || Array.isArray(value) ||
      Object.keys(value).length !== keys.length || keys.some(k => !Object.hasOwn(value, k))) {
    fail('Unsupported fields: ' + what);
  }
}
function plain(value, limit, what) {
  if (typeof value !== 'string' || value.trim() !== value || !value ||
      value.length > limit || /[<>\u0000-\u001f\u007f-\u009f\u2028\u2029\p{Cs}\p{Default_Ignorable_Code_Point}]|(?:https?:\/\/|www\.)/iu.test(value)) {
    fail('Not bounded plain text: ' + what);
  }
  return value;
}
// Keep superscripts distinct while matching equivalent Spanish spelling and spacing.
function comparisonKey(value) {
  return value.toLocaleLowerCase('es').normalize('NFC').replace(/\s+/gu, ' ');
}
function token(value) {
  if (typeof value !== 'string' || !/^[a-zA-Z0-9_-]{1,64}$/.test(value)) fail('Invalid identifier');
  return value;
}
function quote(value) {
  // Kotlin interpolates dollar symbols inside quoted strings; authoring text must not.
  return JSON.stringify(value).replaceAll('$', '\\$');
}

/** Consume the upstream DSL's real validator, then enforce Kiani's much narrower
 * native subset. No actions, score imports, URLs, HTML, agents or scripts cross.
 * Only reviewed authoring content is built; students cannot upload scenes. */
const lessons = new Map([
  ['citizenship', 'OpenMaicVerifiedCitizenship'],
  ['first_aid', 'OpenMaicVerifiedFirstAid'],
  ['problem_solving', 'OpenMaicVerifiedProblemSolving'],
  ['digital_safety', 'OpenMaicVerifiedDigitalSafety'],
  ['savings', 'OpenMaicVerifiedSavings'],
  ['budget', 'OpenMaicVerifiedBudget'],
  ['equations', 'OpenMaicVerifiedEquations'],
  ['fractions', 'OpenMaicVerifiedFractions'],
  ['main-idea', 'OpenMaicVerifiedMainIdea'],
  ['water_cycle', 'OpenMaicVerifiedWaterCycle'],
  ['ecosystem', 'OpenMaicVerifiedEcosystem']
]);

export function compileLesson(authoring) {
  const withPassage = ['main-idea', 'ecosystem', 'water_cycle'].includes(authoring?.card?.id);
  exactKeys(authoring, ['card', 'intro', 'example', 'recall', 'scene', ...(withPassage ? ['passage'] : [])], 'authoring');
  const { card, intro, example, recall, scene } = authoring;
  exactKeys(card, ['id', 'area', 'title', 'summary'], 'card');
  token(card.id);
  for (const field of ['area', 'title', 'summary']) plain(card[field], 240, field);
  exactKeys(recall, ['question', 'hint'], 'recall');
  plain(recall.question, 320, 'recall question');
  plain(recall.hint, 320, 'recall hint');
  if (!recall.question.endsWith('?') || comparisonKey(recall.question) === comparisonKey(recall.hint)) fail('Invalid recall prompt');
  plain(intro, 1600, 'intro');
  plain(example, 1200, 'example');

  if (withPassage) {
    plain(authoring.passage, 800, 'passage');
    if (!example.startsWith(authoring.passage + ' ')) fail('Missing passage in example');
  }
  const checked = validateScene(scene);
  if (!checked.valid) fail('OpenMAIC DSL rejected scene');
  exactKeys(scene, ['id', 'stageId', 'title', 'order', 'type', 'content'], 'scene');
  token(scene.id);
  if (scene.stageId !== card.id || scene.title !== card.title || scene.order !== 0 || scene.type !== 'quiz')
    fail('Unexpected scene identity');
  exactKeys(scene.content, ['type', 'questions'], 'content');
  if (scene.content.type !== 'quiz' || !Array.isArray(scene.content.questions) ||
      scene.content.questions.length < 2 || scene.content.questions.length > 5) fail('Unsupported content');
  const ids = new Set(), prompts = new Set(), usedHints = new Set();
  const explanations = new Set();
  // Room stores zero-based review indices. Keep q1 at index 0 even if the
  // author rearranges the source. Passage order is still validated below.
  const questions = [];
  scene.content.questions.forEach((q, position) => {
    exactKeys(q, ['id', 'type', 'question', 'options', 'answer', 'analysis'], 'question');
    token(q.id);
    if (withPassage && (scene.content.questions.length !== 3 || q.id !== 'q' + (position + 1)))
      fail('Unexpected reading question order');
    if (ids.has(q.id)) fail('Duplicate question ID');
    ids.add(q.id);
    if (q.type !== 'single' || !Array.isArray(q.options) ||
        q.options.length < 2 || q.options.length > 4 ||
        !Array.isArray(q.answer) || q.answer.length !== 1) fail('Only native single-choice questions');
    plain(q.question, 800, 'question');
    const prompt = comparisonKey(q.question);
    if (prompts.has(prompt)) fail('Duplicate question text');
    prompts.add(prompt);
    plain(q.analysis, 1200, 'analysis');
    const values = new Set(), labels = new Set();
    for (const o of q.options) {
      exactKeys(o, ['label', 'value'], 'option');
      token(o.value);
      plain(o.label, 240, 'label');
      const normalized = comparisonKey(o.label);
      if (values.has(o.value) || labels.has(normalized)) fail('Duplicate option');
      values.add(o.value);
      labels.add(normalized);
    }
    const index = q.options.findIndex(o => o.value === q.answer[0]);
    if (index < 0) fail('Unknown answer');
    const hint = plain(reviewHints.get(card.id)?.[q.id], 240, 'review hint');
    const guidance = comparisonKey(hint);
    const explanation = comparisonKey(q.analysis);
    if (explanations.has(explanation)) fail('Duplicate explanation: ' + q.id);
    explanations.add(explanation);
    if (explanation === prompt || labels.has(explanation)) fail("Missing explanation: " + q.id);
    if (usedHints.has(guidance)) fail("Duplicate review hint: " + q.id);
    usedHints.add(guidance);
    if (guidance === prompt || guidance === explanation || labels.has(guidance)) {
      fail('Repeated review hint: ' + q.id);
    }
    if (!/^q[1-5]$/.test(q.id)) fail('Unsupported review index');
    questions[Number(q.id.slice(1)) - 1] = '            OfflineLearningLibrary.Question(' + quote(q.question) +
      ', listOf(' + q.options.map(o => quote(o.label)).join(', ') + '), ' + index + ',\n                ' + quote(q.analysis) +
      ', reviewHint = ' + quote(hint) +
      (withPassage && position < 2 ? ', passage = ' + quote(authoring.passage) : '') + ')';
  });
  if (!lessons.has(card.id)) fail('Unreviewed lesson ID');
  for (const id of Object.keys(reviewHints.get(card.id) ?? {})) {
    if (!ids.has(id)) fail('Missing reviewed question: ' + id);
  }
  if (questions.length !== ids.size) fail('Non-contiguous review indices');
  if (card.id === 'equations') verifyEquations(scene.content.questions);
  if (card.id === 'fractions') verifyFractions(scene.content.questions);
  if (['budget', 'savings'].includes(card.id)) verifyFinance(card.id, scene.content.questions);
  return [
    '// Generated by tools/kale-openmaic/compile.mjs; edit the reviewed JSON source, not this file.',
    'package com.example.ui.components',
    '',
    'internal object ' + lessons.get(card.id) + ' {',
    ...(card.id === "budget" ? budgetConstants(example) : []),
    ...(card.id === "equations" ? ticketConstants(example) : []),
    ...(card.id === "savings" ? savingsConstants(example) : []),
    '    val card = OfflineLearningLibrary.Card(' +
      [card.id, card.area, card.title, card.summary].map(quote).join(', ') + ',',
    '        com.example.domain.pedagogy.LessonRecall(' + quote(recall.question) + ', ' + quote(recall.hint) + '))',
    '',
    '    fun lesson() = OfflineLearningLibrary.Lesson(',
    '        card,',
    '        ' + quote(intro) + ',',
    '        ' + quote(example) + ',',
    '        listOf(',
    questions.join(',\n'),
    '        )',
    '    )',
    '}',
    ''
  ].join('\n');
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  for (const [id, className] of lessons) {
    const source = readFileSync(new URL('./' + id + '.scene.json', import.meta.url), 'utf8');
    if (Buffer.byteLength(source, 'utf8') > 24000) fail('Authoring input too large');
    const lesson = JSON.parse(source);
    if (lesson.card.id !== id) fail('Unexpected lesson file identity');
    const generated = compileLesson(lesson);
    const path = fileURLToPath(new URL('../../app/src/main/java/com/example/ui/components/' + className + '.kt', import.meta.url));
    if (process.argv[2] === '--check') {
      if (readFileSync(path, 'utf8') !== generated) fail('Generated Kotlin differs: ' + id);
      console.log('OpenMAIC reproducible: ' + id);
    } else {
      writeFileSync(path, generated, 'utf8');
    }
  }
}
