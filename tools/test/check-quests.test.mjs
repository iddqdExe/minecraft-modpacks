// Тесты проверки книги квестов JustQuests датапака sbs-core. Запуск: node --test 'tools/test/*.test.mjs'
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { checkQuests, XP_BUDGET } from '../check-quests.mjs';

const xp = (amount) => ({ type: 'justquests:xp', amount });
const have = (item, count = 1) => ({ type: 'justquests:have_item', item, count });
const open = (n) => ({ type: 'justquests:command', command: `function sbs_core:era/open_${n}` });

// Чистая книга: глава 0 (квест и врата), глава 1 (квест после врат 0 и врата 1). Бюджет: 25 и 30 очков.
function cleanBook() {
  return {
    'era_0/flint': { title: 'Кремень', objectives: [have('minecraft:flint', 6)], rewards: [xp(10)] },
    'era_0/gate': { title: 'Врата', team: true, requires: ['sbs_core:era_0/flint'],
      objectives: [have('smithing_progression:flint_axe')], rewards: [xp(15), open(1)] },
    'era_1/kiln': { title: 'Кильн', requires: ['sbs_core:era_0/gate'],
      objectives: [have('minecraft:campfire')], rewards: [xp(10), { type: 'justquests:give_item', item: 'minecraft:bread', count: 4 }] },
    'era_1/gate': { title: 'Врата', team: true, requires: ['sbs_core:era_1/kiln'],
      objectives: [have('minecraft:furnace')], rewards: [xp(20), open(2)] },
  };
}

function writeBook(quests) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'check-quests-'));
  for (const [id, q] of Object.entries(quests)) {
    const f = path.join(dir, 'data', 'sbs_core', 'justquests', 'quests', `${id}.json`);
    fs.mkdirSync(path.dirname(f), { recursive: true });
    fs.writeFileSync(f, JSON.stringify(q));
  }
  return dir;
}

const run = (quests, removed = []) => checkQuests(writeBook(quests), { removed });
const has = (errors, text) => assert.ok(errors.some((e) => e.includes(text)), `нет ошибки «${text}» в ${JSON.stringify(errors)}`);

test('чистая книга — без ошибок', () => {
  assert.deepEqual(run(cleanBook()), []);
});

test('квест без целей', () => {
  const b = cleanBook(); b['era_0/flint'].objectives = [];
  has(run(b), 'no objectives');
});

test('requires на несуществующий квест', () => {
  const b = cleanBook(); b['era_1/kiln'].requires = ['sbs_core:era_0/nothing'];
  has(run(b), 'unknown quest sbs_core:era_0/nothing');
});

test('глава без врат', () => {
  const b = cleanBook(); delete b['era_1/gate'].team;
  has(run(b), 'era_1: 0 gates');
});

test('командный финал девятой главы требует врат восьмой и не открывает десятую', () => {
  const b = cleanBook();
  for (let n = 2; n < 9; n++) {
    b[`era_${n}/gate`] = {
      requires: [`sbs_core:era_${n - 1}/gate`], team: true,
      objectives: [have('minecraft:stone')], rewards: [open(n + 1), xp(XP_BUDGET[n] ?? 10)],
    };
  }
  b['era_9/islands'] = { team: true, requires: ['sbs_core:era_8/gate'], objectives: [have('minecraft:end_stone')] };
  b['era_9/finish'] = { team: true, requires: ['sbs_core:era_9/islands'], objectives: [have('minecraft:chorus_fruit')] };
  assert.deepEqual(run(b), []);
  b['era_9/finish'].category = 'team';
  b['era_9/islands'].category = 'team';
  b['era_9/finish'].rewards = [open(10)];
  has(run(b), 'final chapter');
  delete b['era_9/islands'].requires;
  has(run(b), 'does not require sbs_core:era_8/gate');
});

test('глава с двумя вратами', () => {
  const b = cleanBook(); b['era_0/flint'].team = true;
  has(run(b), 'era_0: 2 gates');
});

test('врата без функции следующей эпохи', () => {
  const b = cleanBook(); b['era_0/gate'].rewards = [xp(15), open(2)];
  has(run(b), 'function sbs_core:era/open_1');
});

test('квест главы 1 не связан с вратами 0', () => {
  const b = cleanBook(); delete b['era_1/kiln'].requires;
  has(run(b), 'does not require sbs_core:era_0/gate');
});

test('бюджет опыта главы вне ±10 %', () => {
  const b = cleanBook(); b['era_0/gate'].rewards = [xp(50), open(1)];
  has(run(b), 'era_0: xp 60');
});

test('награда железом', () => {
  const b = cleanBook(); b['era_1/kiln'].rewards = [xp(10), { type: 'justquests:give_item', item: 'minecraft:iron_ingot', count: 1 }];
  has(run(b), 'forbidden reward minecraft:iron_ingot');
});

test('чугун в награде разрешён', () => {
  const b = cleanBook(); b['era_1/kiln'].rewards = [xp(10), { type: 'justquests:give_item', item: 'primity:cast_iron_ingot', count: 2 }];
  assert.deepEqual(run(b), []);
});

test('цель с убранным предметом', () => {
  const b = cleanBook(); b['era_0/flint'].objectives = [have('primity:flint_axe')];
  has(run(b, ['primity:flint_axe']), 'removed item primity:flint_axe');
});

test('хардлоки и чужие моды в тексте', () => {
  for (const word of ['хардлок', 'Chapters', 'SimpleKiln']) {
    const b = cleanBook(); b['era_0/flint'].description = `Тут ${word} что-то`;
    has(run(b), 'forbidden text');
  }
});

test('предмет, недобываемый в выживании, в цели и в награде — ошибка', () => {
  const book = cleanBook();
  book['era_0/flint'].objectives.push(have('smithing_progression:fiber_string', 2));
  book['era_1/kiln'].rewards.push({ type: 'justquests:give_item', item: 'smithing_progression:fiber_string', count: 4 });
  const errors = run(book);
  has(errors, 'sbs_core:era_0/flint: unobtainable item smithing_progression:fiber_string in objective');
  has(errors, 'sbs_core:era_1/kiln: unobtainable item smithing_progression:fiber_string in reward');
});

// Книга до главы 6: к чистой книге — врата глав 2–5 с опытом ровно по бюджету и врата главы 6 с опытом xp6.
function bookToEra6(xp6) {
  const b = cleanBook();
  const budget = { 2: 80, 3: 110, 4: 140, 5: 165 };
  for (const n of [2, 3, 4, 5, 6]) {
    b[`era_${n}/gate`] = { title: 'Врата', team: true, requires: [`sbs_core:era_${n - 1}/gate`],
      objectives: [have('minecraft:cobblestone')], rewards: [xp(n === 6 ? xp6 : budget[n]), open(n + 1)] };
  }
  return b;
}

test('глава 6: бюджет опыта 650 очков', () => {
  assert.deepEqual(run(bookToEra6(650)), []);
  has(run(bookToEra6(500)), 'era_6: xp 500, budget 650');
});
