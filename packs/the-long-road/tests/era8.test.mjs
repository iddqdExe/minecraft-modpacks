// Из корня репозитория: node --test packs/the-long-road/tests/era8.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = path => fs.readFileSync(new URL(path, root), 'utf8');
const quests = 'justquests/quests/era_8/';
const quest = name => JSON.parse(read(quests + name + '.json'));
const advancement = name => JSON.parse(read('advancement/era_8/' + name + '.json'));
const list = () => fs.readdirSync(fileURLToPath(new URL(quests, root))).map(f => f.replace(/\.json$/, ''));
const prev = 'sbs_core:era_7/gate';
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
    /деревн/i, /Sentry Ruins/i, /крепость с порталом в Энд/i]) {
    assert.match(description, goal);
  }
  assert.match(description, /компасы Smithing/i);
});

test('20 квестов связаны с вратами 7. Все испытания доступны независимо друг от друга', () => {
  const names = list();
  assert.deepEqual(names.sort(), [...marks, 'gate'].sort());
  assert.equal(new Set(names.map(n => quest(n).sort)).size, names.length);
  for (const name of names) {
    const q = quest(name);
    assert.deepEqual(q.requires, [name === 'dragon' ? ref('eyes') : prev], name);
    assert.equal(q.team === true, name === 'gate', name);
    assert.match(q.icon, /^minecraft:/);
    assert.match(q.title, /[А-ЯЁа-яё]/);
    assert.doesNotMatch(q.title + q.description, /tlr_|sbs_core|\w+:\w+|scoreboard|\/quest/i);
    assert.deepEqual(q.objectives.map(o => o.advancement),
      name === 'gate' ? [ref('eyes'), ref('dragon')] : [ref(name)], name);
    for (const goal of q.objectives) {
      assert.equal(goal.type, 'justquests:gain_advancement');
      assert.match(goal.label, /[А-ЯЁа-яё]/);
    }
  }
});

test('пластина перед Экзотическим Оком даёт только опыт и не закрывает доступ к боссу в книге', () => {
  const plate = quest('gravitite');
  const boss = quest('exotic_eye');
  const order = list().sort((a, b) => quest(a).sort - quest(b).sort);
  assert.equal(order[order.indexOf('gravitite') + 1], 'exotic_eye');
  assert.deepEqual(plate['fabric:load_conditions'], boss['fabric:load_conditions']);
  assert.deepEqual(plate.rewards, [{ type: 'justquests:xp', amount: 25 }]);
  for (const step of [/джетпак/i, /Amberoot Deposit/, /золотого янтаря/, /Amber Hourglass/,
    /занит/, /Undershale/, /инертный гравитит/, /алтар/, /осколку амброзиума.*четыре/,
    /один раз на весь мир/, /останется/, /сундука.*команд.*блока/]) {
    assert.match(plate.description, step);
  }
  for (const step of [/алтаре.*пластину гравитита/, /не разбудит Slider/, /компасе.*Sentry Ruins/,
    /каждому.*исправная кирка.*Smithing/i, /алмазную/, /до первого удара оба.*зал/i, /385.*490/,
    /четверть брони и половину твёрдости/, /за пределами Aether.*обычным свойствам/i]) {
    assert.match(boss.description, step);
  }
});

test('у каждого Ока своя подсказка и скрытая отметка без награды', () => {
  const hints = {
    exotic_eye: [/Sentry Ruins/, /Holy Isles/, /Slider/, /светокам/, /ядр.*телепортац/, /×5/, /реактор/],
    wither_eye: [/перв.*три/i, /скелет.*иссушител/, /череп/],
    guardian_eye: [/древн.*страж/i, /монумент/],
    magical_eye: [/рейд/i, /побед/, /заклинател/],
    cold_eye: [/160/, /кост[её]р/, /сена/, /обычном мире/],
    lost_eye: [/−40/, /фонарь/, /резно.*глубинн.*слан/, /обычном мире/],
    rogue_eye: [/центр/, /20 блок/, /горизонтал/, /15/],
    evil_eye: [/горелк/, /чаш/, /воздух/, /последн.*смешивател/],
    corrupted_eye: [/центрифуг/, /биополимер/, /пластиков.*лист/, /резн.*мед/, /500/],
    cryptic_eye: [/верстак/, /пламенн/i, /усиленный зарядоотвод/i, /пламенному конденсатору/],
    black_eye: [/железн.*блок/, /кристаллизатор/, /выход/, /железн.*кристалл/],
    witch_eye: [/скорост/, /огнестойк/, /ночн.*зрени/, /стойк/, /силы II/],
    old_eye: [/маяк/, /3 × 3/, /неб/],
    nether_eye: [/гаст/, /огненн.*шар/],
    undead_eye: [/слабост/, /золот.*яблок/, /дождись/i],
    cursed_eye: [/вихр/, /палат.*испытан/],
  };
  for (const name of eyes) {
    const q = quest(name);
    for (const pattern of hints[name]) assert.match(q.description, pattern, name);
    assert.match(q.title, /Око/);
    assert.match(q.description, wins.includes(name) ? /обязательн/i : /на выбор/i);
  }
  for (const name of marks) {
    assert.deepEqual(advancement(name), { criteria: { world: { trigger: 'minecraft:impossible' } } }, name);
  }
});

test('675 очков за всю главу, еда и жемчуг, одна команда во вратах', () => {
  let total = 0, meals = 0;
  const commands = [];
  for (const name of list()) {
    const { rewards } = quest(name);
    const xp = rewards.filter(r => r.type === 'justquests:xp');
    assert.equal(xp.length, 1);
    assert.ok(xp[0].amount > 0);
    total += xp[0].amount;
    for (const r of rewards) {
      if (r.type === 'justquests:xp') continue;
      if (r.type === 'justquests:command') commands.push([name, r.command]);
      else {
        assert.equal(r.type, 'justquests:give_item');
        if (r.item === 'minecraft:ender_pearl') assert.equal(name, 'gate');
        else {
          assert.match(r.item, /^minecraft:(cooked_beef|cooked_porkchop|baked_potato)$/);
          meals++;
        }
      }
    }
  }
  assert.equal(total, 675);
  assert.equal(meals, 7);
  assert.deepEqual(commands, [['gate', 'function sbs_core:era/open_9']]);
  assert.match(read('function/era/open_9.mcfunction'), /^function sbs_core:era\/set \{n:9,name:"Эндгейм",sub:".+"\}$/m);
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
