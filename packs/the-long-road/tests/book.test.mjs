import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';
import { checkQuests } from '../../../tools/check-quests.mjs';
import { before, book, chapters, items, marks, quest, text } from './book-data.mjs';

const pack = new URL('../pack/', import.meta.url);
const file = name => fs.readFileSync(new URL(name, pack), 'utf8');
const fn = name => file('datapacks/sbs-core/data/sbs_core/function/' + name + '.mcfunction');

test('в сборке одна книга, закреплённый движок, партии и закрытый редактор', () => {
  for (const name of ['mods/justquests.pw.toml', 'config/justquests.json'])
    assert.ok(!fs.existsSync(new URL(name, pack)), name);
  const old = new URL('datapacks/sbs-core/data/sbs_core/justquests/quests/', pack);
  if (fs.existsSync(old)) assert.ok(!fs.readdirSync(old, { recursive: true }).some(name => name.endsWith('.json')));
  assert.doesNotMatch(file('index.toml'), /justquests/i);
  assert.match(file('mods/core-rpg-quests-engine.pw.toml'), /version = "vYyHpLx8"/);
  const config = file('config/corerpg_quests/server.toml');
  for (const key of ['enabled', 'right_click_harvest', 'single_crop_harvest', 'right_click_tools'])
    assert.ok(config.split('\n').includes(key + ' = false'));
  assert.match(config, /parties_enabled = true/);
  assert.match(config, /editor_permission_level = 2/);
  assert.equal(book.loot_crate_drops, false);
  assert.deepEqual(checkQuests(fileURLToPath(pack)), []);
});

test('при захвате мыши две свободные клавиши Core RPG не дают SDL индекс −1', () => {
  const options = file('options.txt').split('\n');
  for (const action of ['team', 'cycle_tracker']) {
    const key = 'key_key.corerpg_quests.' + action + ':';
    assert.deepEqual(options.filter(line => line.startsWith(key)), [key + 'key.keyboard.unknown']);
  }
});

test('каждая глава приносит пять уровней по ванильной кривой', () => {
  const total = level => level <= 16 ? level ** 2 + 6 * level : level <= 31
    ? 2.5 * level ** 2 - 40.5 * level + 360 : 4.5 * level ** 2 - 162.5 * level + 2220;
  let main = 0, side = 0;
  for (const [i, ch] of chapters.entries()) {
    assert.match(ch.title, new RegExp('^' + i + ' · [А-Я]'));
    assert.equal(ch.quests.filter(q => !q.optional).length, [11,10,9,10,12,12,12,11,9,10][i]);
    for (const q of ch.quests) {
      const points = q.rewards.find(r => r.type === 'xp').xp;
      if (q.optional) side += points;
      else main += points;
    }
    assert.equal(main, total((i+1)*5));
  }
  assert.equal(main, 5345);
  assert.equal(side, 1519);
});

test('команда табло остаётся независимой от партии, повторные врата не понижают эпоху', () => {
  assert.match(fn('load'), /^team add sbs_road$/m);
  assert.match(fn('tick'), /^team join sbs_road @a\[team=\]$/m);
  assert.doesNotMatch(fn('tick') + fn('load') + fn('era/set'), /team modify|justquests/i);
  assert.match(fn('era/set'), /if score #world sbs_core.era matches .*run return 0/);
  for (let n = 1; n <= 9; n++) assert.ok(fn('era/open_' + n).includes('sbs_core:era/set {n:' + n + ','));
});

test('вступление, авторство и новые правила', () => {
  const hello = text('e0/welcome');
  for (const re of [/«Партия»/, /пригласите/i, /до|потом/, /«Отметить»/, /WurfilaXDD/, /Gradual Tech Survival/, /смерти опыт сохраняется/, /35/]) assert.match(hello, re);
  assert.doesNotMatch(hello, /Team|Check/);
  assert.equal(quest('e0/welcome').tasks[0].type, 'checkmark');
  assert.match(text('e0/sleep'), /всем игрокам/);
  assert.match(text('e0/stone'), /руд и плавку опыта нет/);
});

test('короткое название второй главы совпадает с подсказкой и титром врат', () => {
  assert.equal(chapters[1].title, '1 · Обжиг');
  // При 1280×760 и масштабе 2 длинная фраза обрывалась у поля поиска на «ки».
  assert.deepEqual(chapters[1].subtitle, ['Обжиг глины на костре и каменная кирка']);
  assert.match(text('e0/gate'), /«Обжиг»/);
  assert.match(fn('era/open_1'), /name:"Обжиг"/);
});

test('шесть инструментов 2×2, кремень до гравия, топор до верстака', () => {
  const tip = text('e0/shovel');
  assert.match(tip, /книге рецептов.*слева.*навершие над нитью.*справа две палки.*нить из волокна/);
  for (const re of [/Shift/, /ПКМ/, /обычному камню или булыжнику/, /2×2/, /лопаты, топора, кирки, мотыги, меча или копья/]) assert.match(tip, re);
  assert.match(text('e0/flint'), /земле/);
  assert.deepEqual(items('e0/fiber'), ['smithing_progression:fiber', 'minecraft:string']);
  for (const [id, dep] of [['gravel','shovel'], ['shovel','flint'], ['table','axe']]) assert.ok(before('e0/'+id).has('e0/'+dep));
  assert.equal(quest('e0/gravel').tasks[0].block, 'minecraft:gravel');
  assert.doesNotMatch(text('e1/defense'), /уби[йт]/);
  assert.match(text('e1/fire'), /Факел .*не подходит/);
  assert.match(text('e1/furnace'), /Пользоваться.*25/);
  assert.match(text('e2/raw'), /одну сырую медь за блок обычной или глубинносланцевой руды/);
});

test('книга подсказывает, где искать скрытое железо на Y 16…40', () => {
  assert.match(text('e3/ore'), /−48…16.*16…40.*воздух/);
});

test('книга различает выход меди из сырья, сырого блока и двух видов руды в Create', () => {
  assert.match(text('e4/mill'), /сырой меди.*одну порцию.*девять медных самородков.*50 %.*глины/);
  const wheels = text('e5/wheels');
  assert.match(wheels, /медной руды.*одну.*75 %.*глубинносланцевой.*две/i);
  assert.match(wheels, /сырой меди.*одна порция.*блока сырой меди девять.*не даёт самородков опыта/);
});

test('ступени брони и кирки до незерита', () => {
  let prev = 'e1/leather';
  for (const [id, type] of [['e1/leather','leather'], ['e2/gate','copper'], ['e4/chain','chainmail'], ['e4/armor','iron'], ['e5/gold','golden'], ['e5/armor','diamond'], ['e6/armor','netherite'], ['e9/finish','enderitemod:enderite']]) {
    const metal = type.includes(':') ? type : 'minecraft:' + type;
    if (prev !== id) assert.ok(before(id).has(prev), id);
    for (const piece of ['chestplate', 'leggings', 'helmet', 'boots']) {
      const extra = ['diamond','netherite','enderitemod:enderite'].includes(type) && ['helmet','boots'].includes(piece);
      const target = extra ? id.slice(0,3) + 'full' : id;
      assert.equal(!!quest(target).optional, extra);
      assert.ok(items(target).includes(metal + '_' + piece));
    }
    prev = id;
  }
  for (const [id, dep] of [['e4/chain','e4/iron'], ['e5/nuggets','e4/core'], ['e6/debris','e5/armor'], ['e6/debris','e5/pick']])
    assert.ok(before(id).has(dep));
  assert.match(text('e5/nuggets'), /железной киркой/);
  assert.match(text('e5/diamond'), /золотой киркой/);
});

test('ветки хозяйства, приручения, транспорта и производства не закрывают основную линию', () => {
  for (const id of ['e1/pen','e1/garden','e1/fish','e1/boar','e2/tavern','e2/village','e3/dungeon','e4/saw','e4/wash','e4/farm','e5/train','e6/generators','e6/wood','e6/exo','e7/wind','e7/qio','e7/suit','e8/moa','e8/zanite','e8/local','e9/shulker','e9/elytra']) {
    assert.ok(quest(id).optional && !before('e9/finish').has(id), id);
  }
  assert.equal(quest('e1/boar').tasks[0].entity, 'smithing_progression:boar');
  assert.match(text('e1/boar'), /сырой курицы/);
  assert.match(text('e4/wash'), /булыжник.*жернова.*гравий.*воду.*самородка/i);
  assert.ok(marks('e8/moa').includes('aether_ii:incubate_moa'));
});

test('энергия без предметов Mekanism, базовые ступени, корпуса и оборотные детали', () => {
  assert.doesNotMatch(JSON.stringify(chapters[6]), /mekanism:|дрон/i);
  assert.match(text('e6/drive'), /6 слитков никеля.*3 слитка чугуна.*4 катушки.*точного механизма.*латунный корпус/);
  assert.match(text('e6/cores'), /ПКМ по главному блоку.*одно ядро.*ещё раз.*провер/);
  assert.match(text('e6/machines'), /один блок.*Литейный цех.*ядра/);
  assert.match(text('e6/double'), /2 пыл.*руды Незера.*6 малых.*алмазной пыли.*0,6–0,7.*двигателей в сборщике.*нефтеперерабатывающего завода.*аддона скорости/);
  assert.match(text('e6/power'), /углегенератор \(Основной\).*энергоячейка \(Основная\).*Термогенератор.*не засчитывается/);
  assert.match(text('e6/orb'), /зарядную сферу.*два основных зарядоотвода/);
  assert.match(text('e6/gate'), /четвёрку.*один игрок.*разных игроков.*автоматически/);
  assert.doesNotMatch(text('e5/gate'), /вместе с портами/);
});

test('центрифуга без сборщика, НПЗ, аддоны и полёт', () => {
  assert.deepEqual(quest('e6/oil').dependencies, ['e6/double']);
  assert.ok(before('e6/addons').has('e6/oil'));
  const oil = text('e6/oil');
  assert.doesNotMatch(oil, /Processing Unit/);
  assert.match(oil, /3 стеклянные бутылочки.*2 двигателя.*2 медных слитка.*2 железных блока.*угольную пыль.*углеволокно/);
  assert.match(oil, /без модулей.*тяжёлое масло.*по 5 ядер.*первый модуль.*нафт.*второй.*серную кислоту.*тяжёлое масло.*песком.*дизел/i);
  assert.match(oil, /аддон жидкости.*нафты с песком.*полимерную смолу.*печи.*пшеницу с водой.*сырой биополимер.*с водой.*пластик/);
  assert.match(file('config/oritech-common.toml'), /^\s*layeredExtenders\s*=\s*false\s*$/m);
  assert.match(text('e6/addons'), /среднее качество ядер.*вниз.*разных сторон.*два места/);
  assert.match(text('e6/exo'), /батаре.*порох.*блок редстоуна и два огненных порошка.*турботоплив.*энерги/);
});

test('на карточках видны русские названия целей и размер стопки', () => {
  for (const ch of chapters) for (const q of ch.quests) for (const t of q.tasks) {
    assert.match(t.title ?? '', /[а-яё]/i, t.id);
    if (t.type === 'item' && t.count > 1) assert.ok(t.title.includes('×' + t.count), t.id);
  }
});

test('число заданий и цель по уровню в документации совпадают с книгой', () => {
  const count = chapters.flatMap(ch => ch.quests).length;
  assert.ok(file('../README.md').includes('В книге ' + count + ' задания'));
  for (const name of ['../PROGRESSION.md', '../README.md']) {
    assert.match(file(name), /35-.*к концу эпохи 6/);
    assert.doesNotMatch(file(name), /нет ни запаса сердец|109 заданий/);
  }
});
