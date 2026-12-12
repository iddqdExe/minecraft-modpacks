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

test('кремнёвый топор делается в инвентаре до получения первых досок', () => {
  const data = path.resolve(quests, '../../..');
  const axe = JSON.parse(fs.readFileSync(path.join(data, 'smithing_progression/recipe/flint_axe.json'), 'utf8'));
  assert.equal(axe.type, 'minecraft:crafting_shaped');
  assert.equal(axe.result.id, 'smithing_progression:flint_axe');
  assert.equal(axe.result.count ?? 1, 1);
  assert.equal(axe.pattern.length, 2);
  const rows = axe.pattern.map(row => {
    assert.equal(row.length, 2);
    return [...row].map(symbol => axe.key[symbol]);
  });
  assert.deepEqual(rows, [
    ['smithing_progression:flint_axe_head', 'minecraft:stick'],
    ['#c:strings', 'minecraft:stick'],
  ]);
  assert.match(text('era_0/flint_axe'), /2×2/);
  assert.deepEqual(quest('era_0/crafting_table').requires, ['sbs_core:era_0/flint_axe']);
});

test('после эпохи 6 книга и титр ведут к работающей индустрии', () => {
  const title = fs.readFileSync(path.resolve(quests, '../../function/era/open_7.mcfunction'), 'utf8');
  for (const hint of [text('era_6/gate'), title]) {
    assert.doesNotMatch(hint, /появятся|портом Mekanism/);
    assert.match(hint, /×5/);
    assert.match(hint, /реактор/);
  }
});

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
  assert.match(text('era_0/welcome'), /глав 0–6.*WurfilaXDD/);
});

// Глава 6 «Энергия» (эпоха 6): квесты друга по Oritech и Powah под эту сборку.
const era6 = () => fs.readdirSync(path.join(quests, 'era_6')).map((f) => `era_6/${f.replace(/\.json$/, '')}`);

// Проверяем предметы целиком. Например, ядра 4–7 не должны попадать даже в цели и значки.
const have = (item, count = 1) => ({ type: 'justquests:have_item', item, count });
const goals = {
  nickel_coil: [have('oritech:nickel_ingot', 16), have('oritech:magnetic_coil', 4)],
  motor: [have('oritech:motor', 4)],
  cores: [have('oritech:machine_core_2', 4), have('oritech:machine_core_3', 2)],
  dielectric: [have('powah:dielectric_paste', 16), have('powah:dielectric_casing', 2)],
  powah_gen: [have('powah:furnator_basic'), have('powah:energy_cell_basic')],
  powah_orb: [have('powah:energizing_orb'), have('powah:energizing_rod_basic', 2)],
  powah_tiers: [have('powah:steel_energized', 16), have('powah:crystal_blazing', 8), have('powah:energy_cell_hardened')],
  pulverizer_foundry: [have('oritech:pulverizer'), have('oritech:foundry')],
  ore_doubling: [have('oritech:iron_dust', 16), have('oritech:gold_dust', 8)],
  unified_steel: [have('oritech:steel_ingot', 16)],
  assembler: [have('oritech:assembler')],
  oil_refinery: [have('oritech:centrifuge'), have('oritech:refinery'), have('oritech:plastic_sheet', 8)],
  addons: [have('oritech:machine_extender', 2), have('oritech:machine_speed_addon'), have('oritech:machine_efficiency_addon')],
  jetpack: [have('oritech:jetpack')],
  gate: [have('oritech:motor', 4), have('oritech:machine_core_3', 4), have('powah:dielectric_casing', 4)],
};

test('цели и значки главы 6 не требуют предметов следующей эпохи', () => {
  for (const [name, expected] of Object.entries(goals)) {
    const q = quest(`era_6/${name}`);
    assert.deepEqual(q.objectives, expected, name);
    assert.ok(expected.some(o => o.item === q.icon), name);
  }
});

test('все 15 квестов энергии достижимы от врат 5 без циклов', () => {
  assert.deepEqual(era6().sort(), Object.keys(goals).map(n => `era_6/${n}`).sort());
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

test('командные врата 6 открывают индустрию', () => {
  const gate = quest('era_6/gate');
  assert.equal(gate.team, true);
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

test('первая катушка и латунный корпус доступны до стали', () => {
  const coil = text('era_6/nickel_coil');
  assert.match(coil, /6 слитков никеля.*3 слитка чугуна.*4 катушки/i);
  assert.match(coil, /генератор.*электропеч.*латунн[а-яё]* корпус/i);
});

test('ядра ставятся по одному ПКМ, для проверки сборки нужен ещё один щелчок', () => {
  const cores = text('era_6/cores');
  assert.match(cores, /ядр[а-яё]*.*ПКМ по главному блоку/i);
  assert.match(cores, /ещё раз.*ПКМ.*провер/i);
  assert.doesNotMatch(cores, /появятся полупрозрачные/);
});

test('при layeredExtenders = false лимит расширителей общий для всех сторон', () => {
  const config = fs.readFileSync(path.join(here, '../pack/config/oritech-common.toml'), 'utf8');
  assert.match(config, /^\s*layeredExtenders\s*=\s*false\s*$/m);
  for (const id of ['era_6/cores', 'era_6/addons']) {
    assert.match(text(id), /средн[а-яё]* качеств[а-яё]* ядер.*вниз/i);
    assert.doesNotMatch(text(id), /сло[яёе]/i);
  }
  assert.match(text('era_6/addons'), /разн[а-яё]* сторон[а-яё]*.*два места/i);
});

test('Powah требует Furnator и ячейку Basic, затем сферу и два стержня Basic', () => {
  const gen = quest('era_6/powah_gen');
  assert.match(gen.description, /задания.*Furnator \(Basic\).*Energy Cell \(Basic\)/i);
  assert.match(gen.description, /термогенератор.*не засчит/i);
  const orb = quest('era_6/powah_orb');
  assert.match(orb.description, /два стержня.*Energizing Rod \(Basic\)/i);
});

test('сталь идёт в моторы из сборщика, НПЗ и ускорение', () => {
  const steel = text('era_6/unified_steel');
  assert.match(steel, /мотор[а-яё]* в сборщике.*НПЗ.*Speed Addon/i);
  assert.doesNotMatch(steel, /сталь нужна сборщику|нужна.*центрифуге/i);
});

test('джетпак можно собрать с редстоуном и заправить турботопливом', () => {
  const jetpack = text('era_6/jetpack');
  assert.match(jetpack, /батаре[а-яё]*.*порох/i);
  assert.match(jetpack, /блок редстоуна.*два огненных порошка/i);
  assert.match(jetpack, /турботоплив[а-яё]*.*энерги/i);
});

test('врата объясняют зачёт каждой четвёрки и получение награды', () => {
  const gate = text('era_6/gate');
  assert.match(gate, /каждую четвёрку.*один игрок/i);
  assert.match(gate, /разные четвёрки.*разных игроков/i);
  assert.match(gate, /заберите награду/i);
});

test('врата 5 не обещают главу энергии «вместе с портами»: она уже в книге', () => {
  assert.doesNotMatch(text('era_5/gate'), /появятся в книге вместе с портами/);
  assert.match(text('era_5/gate'), /Эпох[а-яё]* 6 · Энергия/);
});
