// Факты книги квестов эпох 0–6 против конфигов сборки и модов.
// Запуск из корня хаба: node --test packs/the-long-road/tests/book.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const quests = path.join(here, '..', 'pack', 'datapacks', 'sbs-core', 'data', 'sbs_core', 'justquests', 'quests');
const quest = (id) => JSON.parse(fs.readFileSync(path.join(quests, `${id}.json`), 'utf8'));
const text = (id) => quest(id).description;

test('меч не обещает открытие после убийств: в сборке sword_combat_unlock = false', () => {
  assert.doesNotMatch(text('era_1/flint_defense'), /убит/);
});

test('печь не разжигают факелом: Primity убирает факелы из поджигателей Ignity', () => {
  assert.doesNotMatch(text('era_1/stone_furnace'), /разжига[а-яё]* факел/i);
  assert.match(text('era_1/stone_furnace'), /огнив/);
});

test('достижение кильна разрешает пользоваться печью, а не открывает её рецепт', () => {
  for (const id of ['era_1/kiln', 'era_1/stone_furnace']) assert.doesNotMatch(text(id), /рецепт[а-яё]* (печи|откро)/, id);
});

test('ступени кирок для руд: золото — железной киркой, алмазы — золотой', () => {
  assert.match(text('era_3/gold_nuggets'), /железн[а-яё]* кирк/i);
  assert.match(text('era_5/diamond_dust'), /золот[а-яё]* кирк/i);
});

test('медная броня — улучшение кожаной (врата 2 требуют полный комплект)', () => {
  assert.match(text('era_2/copper_armor'), /кожан/i);
});

test('приветствие не приписывает другу все квесты глав', () => {
  assert.doesNotMatch(text('era_0/welcome'), /написал WurfilaXDD/);
  assert.match(text('era_0/welcome'), /основаны/);
});

// Глава 6 «Энергия» (эпоха 6): квесты друга по Oritech и Powah под эту сборку.
const era6 = () => fs.readdirSync(path.join(quests, 'era_6')).map((f) => `era_6/${f.replace(/\.json$/, '')}`);

test('все 15 квестов энергии достижимы от врат 5 без циклов', () => {
  const names = [
    'nickel_coil', 'motor', 'cores', 'dielectric', 'powah_gen', 'powah_orb', 'powah_tiers',
    'pulverizer_foundry', 'ore_doubling', 'unified_steel', 'assembler', 'oil_refinery', 'addons', 'jetpack', 'gate',
  ];
  assert.deepEqual(era6().sort(), names.map(n => `era_6/${n}`).sort());
  const done = new Set(['sbs_core:era_5/gate']);
  const pending = new Map(era6().map(id => [`sbs_core:${id}`, quest(id).requires]));
  while (pending.size) {
    const ready = [...pending].filter(([, deps]) => deps?.length && deps.every(dep => done.has(dep)));
    assert.ok(ready.length, `недостижимы: ${[...pending.keys()]}`);
    for (const [id] of ready) {
      done.add(id);
      pending.delete(id);
    }
  }
});

const have = (item, count) => ({ type: 'justquests:have_item', item, count });

test('командные врата 6 требуют три четвёрки и открывают индустрию', () => {
  const gate = quest('era_6/gate');
  assert.equal(gate.team, true);
  assert.deepEqual(gate.objectives, [
    have('oritech:motor', 4), have('oritech:machine_core_3', 4), have('powah:dielectric_casing', 4),
  ]);
  assert.deepEqual(gate.requires, ['sbs_core:era_6/assembler', 'sbs_core:era_6/powah_tiers', 'sbs_core:era_6/ore_doubling']);
  assert.deepEqual(gate.rewards.filter(r => r.type === 'justquests:command'), [
    { type: 'justquests:command', command: 'function sbs_core:era/open_7' },
  ]);
});

test('награды главы 6 — 650 опыта, еда и трубы, без предметов следующей эпохи', () => {
  const food = ['minecraft:cooked_beef', 'minecraft:cooked_porkchop', 'minecraft:baked_potato'];
  let xp = 0;
  for (const id of era6()) {
    for (const reward of quest(id).rewards) {
      if (reward.type === 'justquests:xp') xp += reward.amount;
      else if (reward.type === 'justquests:command') assert.equal(id, 'era_6/gate');
      else {
        assert.equal(reward.type, 'justquests:give_item', id);
        if (reward.item === 'oritech:energy_pipe') {
          assert.equal(id, 'era_6/gate');
          assert.equal(reward.count, 32);
        } else assert.ok(food.includes(reward.item), `${id}: ${reward.item}`);
      }
    }
  }
  assert.equal(xp, 650);
});

test('глава 6 не ссылается на номера эпох друга (у него Oritech — эпоха 3, Mekanism — 4)', () => {
  for (const id of era6()) assert.doesNotMatch(text(id), /Эпох[а-яё]* [34]\b/, id);
});

test('глава 6: Mekanism ещё не в сборке — о нём только врата', () => {
  for (const id of era6().filter((q) => q !== 'era_6/gate')) assert.doesNotMatch(text(id), /Mekanism/i, id);
});

test('измельчитель — не мультиблок: ядра машин нужны литейной печи, не ему', () => {
  assert.doesNotMatch(text('era_6/pulverizer_foundry'), /измельчител[а-яё]*[^.]*ядр/i);
});

test('джетпак без дронов: дрон-порт — эпоха 7', () => {
  assert.doesNotMatch(text('era_6/jetpack'), /дрон/i);
});

test('первая центрифуга доступна после стали без сборщика и Processing Unit', () => {
  const oil = quest('era_6/oil_refinery');
  assert.deepEqual(oil.requires, ['sbs_core:era_6/unified_steel']);
  assert.doesNotMatch(oil.description, /Processing Unit/i);
  assert.match(oil.description, /3 стеклянные бутылочки.*2 мотора.*2 медных слитка.*2 железных блока/i);
  assert.match(oil.description, /угольн[а-яё]* пыл[а-яё]*.*углеволокн/i);
  assert.deepEqual(quest('era_6/addons').requires, ['sbs_core:era_6/assembler', 'sbs_core:era_6/oil_refinery']);
});

test('НПЗ разделяет нефть по модулям, дизель требует ещё одного прохода', () => {
  const oil = text('era_6/oil_refinery');
  assert.match(oil, /без модулей.*тяжёлое масло/i);
  assert.match(oil, /первый модуль.*нафт.*второй.*серную кислоту/i);
  assert.match(oil, /по 5 ядер/i);
  assert.match(oil, /тяжёлое масло.*песком.*дизел/i);
});

test('пластик в центрифуге — с жидкостным аддоном, из биополимера без печи', () => {
  const oil = text('era_6/oil_refinery');
  assert.match(oil, /Machine Fluid Addon/);
  assert.match(oil, /нафт[а-яё]* с песком.*полимерн[а-яё]* смол[а-яё]*.*печи/i);
  assert.match(oil, /прессованн[а-яё]* пшениц[а-яё]* с водой.*сырой биополимер.*с водой.*пластик/i);
});

test('руды ×2: 2 пыли с сырого металла и алмазная пыль', () => {
  assert.match(text('era_6/ore_doubling'), /2 пыл/);
  assert.match(text('era_6/ore_doubling'), /алмазн[а-яё]* пыл/i);
  assert.match(text('era_6/ore_doubling'), /руды Незера.*измельчител[а-яё]*.*6 малых/i);
  assert.match(text('era_6/ore_doubling'), /0,6–0,7/);
});

test('мотор руками — из чугуна и точного механизма', () => {
  assert.match(text('era_6/motor'), /чугун/i);
  assert.match(text('era_6/motor'), /точн[а-яё]* механизм/i);
});

test('врата 5 не обещают главу энергии «вместе с портами»: она уже в книге', () => {
  assert.doesNotMatch(text('era_5/gate'), /появятся в книге вместе с портами/);
  assert.match(text('era_5/gate'), /Эпох[а-яё]* 6 · Энергия/);
});
