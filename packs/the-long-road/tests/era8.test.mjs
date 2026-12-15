// Из корня репозитория: node --test packs/the-long-road/tests/era8.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { before, marks as tasks, quest as getQuest, text } from './book-data.mjs';

const root = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = path => fs.readFileSync(new URL(path, root), 'utf8');
const quest = key => ({ description: text('e8/' + key) });
const advancement = name => JSON.parse(read('advancement/era_8/' + name + '.json'));
const ref = name => 'sbs_core:era_8/' + name;
const wins = ['exotic_eye', 'wither_eye', 'guardian_eye', 'magical_eye'];
const trials = ['cold_eye', 'lost_eye', 'rogue_eye', 'evil_eye', 'corrupted_eye', 'cryptic_eye',
  'black_eye', 'witch_eye', 'old_eye', 'nether_eye', 'undead_eye', 'cursed_eye'];
const eyes = [...wins, ...trials];
const flags = ['gravitite', ...eyes];
const marks = [...flags, 'eyes', 'dragon'];

test('книга объясняет цену восстановления Ока, смену выбора и подтверждение', () => {
  const text = quest('eyes').description;
  for (const step of [/потеряли/i, /обычным оком Эндера/i, /пустую рамку/i, /стоя/i, /10 секунд/i, /одно око Эндера/i]) {
    assert.match(text, step);
  }
});

test('книга объясняет активацию и повторное использование путевого компаса', () => {
  const { description } = quest('eyes');
  for (const step of [/компас/i, /основную руку/i, /вторую.*пустой/i, /присев/i, /выберите цель/i, /держите компас/i]) {
    assert.match(description, step);
  }
});

test('книга называет четыре цели Smithing и три дополнительных маршрута', () => {
  const { description } = quest('eyes');
  for (const goal of [/монумент/i, /аванпост/i, /крепость Незера/i, /бастион/i,
    /деревн/i, /Руины стражей/i, /крепость с порталом в Энд/i]) {
    assert.match(description, goal);
  }
  assert.match(description, /компасы Smithing/i);
});

test('четыре победы и три независимые группы, порог берётся из мировых отметок', () => {
  for (const [i, key] of ['exotic', 'wither', 'guardian', 'raid'].entries()) {
    assert.deepEqual(tasks('e8/' + key), [ref(wins[i])]);
    assert.ok(before('e8/eyes').has('e8/' + key));
  }
  assert.ok(before('e8/exotic').has('e8/gravitite'));
  const groups = ['field', 'industry', 'adventure'];
  const all = [];
  for (const key of groups) {
    const goals = tasks('e8/' + key);
    assert.equal(goals.length, 4);
    all.push(...goals);
    assert.ok(!before('e8/gate').has('e8/' + key));
    assert.ok(before('e8/' + key).has('e7/gate'));
  }
  assert.deepEqual(all.sort(), trials.map(ref).sort());
  assert.deepEqual(tasks('e8/eyes'), [ref('eyes')]);
  assert.deepEqual(tasks('e8/gate'), [ref('eyes'), ref('dragon')]);
  assert.match(read('function/era/open_9.mcfunction'), /^function sbs_core:era\/set \{n:9,name:"Эндгейм",sub:".+"\}$/m);
});

test('скрытые отметки не выдают вторые Ока, победа запоминается сразу', () => {
  for (const key of marks) {
    assert.deepEqual(advancement(key), { criteria: { world: { trigger: 'minecraft:impossible' } } });
  }
  assert.equal(advancement('kill').rewards.function, 'sbs_core:era_8/remember');
  assert.match(read('function/era_8/remember.mcfunction'), /#dragon sbs_core.era 1/);
  assert.match(read('function/era_8/sync.mcfunction'), /minecraft:end\/kill_dragon/);
});

test('подсказки к опасным испытаниям', () => {
  assert.match(text('e8/exotic'), /дезинтегратор не будит Слайдера/);
  assert.match(text('e8/field'), /3×3.*девяти железных блоков/);
  assert.match(text('e8/adventure'), /прямым попаданием.*не взрывом.*карту палат испытаний/);
  assert.match(text('e8/industry'), /резной меди.*вручную.*кристаллизатор/i);
});

test('книга только читает флаги пластины и Ок и выдаёт недостающие отметки при позднем входе', () => {
  const fn = name => read('function/era_8/' + name + '.mcfunction');
  assert.match(read('function/load.mcfunction'), /^schedule function sbs_core:era_8\/watch 1s replace$/m);
  assert.doesNotMatch(read('function/tick.mcfunction'), /era_8/);
  assert.match(fn('watch'), /^schedule function sbs_core:era_8\/watch 5s replace$/m);
  assert.match(fn('watch'), /if entity @a if predicate sbs_core:era_8\/enabled run function sbs_core:era_8\/sync/);
  assert.deepEqual(JSON.parse(read('predicate/era_8/enabled.json')), {
    type: 'minecraft:int_value_check', test: 1,
    value: { type: 'minecraft:score', target: { type: 'minecraft:fixed', name: '#enabled' }, score: 'tlr_eyes', fallback: 0 },
  });
  const all = ['watch', 'sync', 'remember'].map(fn).join('\n');
  assert.doesNotMatch(all, /eyes\/grant|\bgive |\brevoke |scoreboard (players|objectives) .+ tlr_eyes|tlr_tech|#world/);
  const grants = all.split('\n').filter(line => line.includes('advancement grant'));
  assert.equal(grants.length, marks.length);
  const beforeChecks = fn('sync').split('run return 0')[0];
  for (const name of marks) {
    const filter = flags.includes(name) ? 'if score #' + name + ' tlr_eyes matches 1 '
      : name === 'dragon' ? 'if score #dragon sbs_core.era matches 1 ' : '';
    const mark = ref(name);
    const grant = 'execute ' + filter + 'as @a[advancements={' + mark
      + '=false}] run advancement grant @s only ' + mark;
    assert.ok(grants.includes(grant), name);
    if (flags.includes(name)) assert.ok(beforeChecks.includes(grant), name);
  }
});

test('все 65 536 наборов Ок, включая 495 способов выбрать ровно восемь испытаний', () => {
  // Считаем по условиям из самой функции. Выполнение команд проверяет серверный GameTest.
  const sync = read('function/era_8/sync.mcfunction');
  const required = [...sync.matchAll(/^execute unless score #(\w+) tlr_eyes matches 1 run return 0$/gm)].map(m => m[1]);
  const choices = [...sync.matchAll(/^execute if score #(\w+) tlr_eyes matches 1 run scoreboard players add #trials sbs_core\.era 1$/gm)].map(m => m[1]);
  const threshold = Number(sync.match(/^execute unless score #trials sbs_core\.era matches (\d+)\.\. run return 0$/m)[1]);
  assert.equal(required.length, wins.length);
  assert.equal(choices.length, trials.length);
  assert.equal(sync.match(/^scoreboard players set #trials sbs_core\.era 0$/gm)?.length, 1);
  let minimum = 0;
  for (let mask = 0; mask < 1 << eyes.length; mask++) {
    const has = name => Boolean(mask & (1 << eyes.indexOf(name)));
    const actual = required.every(has) && choices.filter(has).length >= threshold;
    const selected = trials.filter(has).length;
    assert.equal(actual, wins.every(has) && selected >= 8, mask.toString(2));
    if (actual && selected === 8) minimum++;
  }
  assert.equal(minimum, 495);
});

test('каждая подсказка называет то же Око, что и соответствующая цель справа', () => {
  for (const key of ['field', 'industry', 'adventure']) {
    const group = getQuest('e8/' + key);
    group.tasks.forEach((task, i) => assert.ok(group.description[i].startsWith(task.title), task.title));
  }
});
