// Из корня репозитория: node --test packs/the-long-road/tests/era9.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';

const root = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = file => JSON.parse(fs.readFileSync(new URL(file + '.json', root), 'utf8'));
const folder = 'justquests/quests/era_9/';
const quest = name => read(folder + name);
const mark = name => read('advancement/era_9/' + name);
const id = name => 'sbs_core:era_9/' + name;
const gate = read('justquests/quests/era_8/gate');
const prev = 'sbs_core:era_8/gate';
const route = {
  islands: [prev, id('islands')],
  survey: [id('islands'), id('survey')],
  ore: [id('islands'), id('ore')],
  scrap: [id('ore'), 'enderitemod:enderite_scrap'],
  ingot: [id('scrap'), 'enderitemod:obtain_enderite_ingot'],
  upgrade: [id('ingot'), id('upgrade')],
};
const hidden = ['islands', 'survey', 'ore', 'upgrade'];

test('врата после дракона ведут на острова без обещания будущей главы', () => {
  assert.doesNotMatch(gate.description, /появятся в обновлении/);
  assert.match(gate.description, /жемчуг Эндера.*внешние острова/);
  assert.deepEqual(gate.requires, ['sbs_core:era_7/gate']);
  assert.deepEqual(gate.objectives.map(o => o.advancement), ['sbs_core:era_8/eyes', 'sbs_core:era_8/dragon']);
  assert.deepEqual(gate.rewards.map(r => r.command).filter(Boolean), ['function sbs_core:era/open_9']);
});

test('командный финал без десятых врат, разведку можно пропустить', () => {
  // В отличие от промежуточных эпох, здесь несколько командных заданий и нет перехода дальше.
  // JustQuests 0.6.6 берёт главу для категории team из папки. Это проверяет и GameTest.
  const files = fs.readdirSync(new URL(folder, root));
  assert.deepEqual(files.sort(), Object.keys(route).map(n => n + '.json').sort());
  const seen = new Set([prev]);
  let sort = 0;
  for (const [name, [parent, advancement]] of Object.entries(route)) {
    const q = quest(name);
    assert.equal(q.category, 'team', name);
    assert.equal(q.team, true, name);
    assert.ok(!q.repeatable && !q.requiresMin && q.sort > sort, name);
    sort = q.sort;
    assert.deepEqual(q.requires, [parent]);
    assert.ok(seen.has(parent), name);
    seen.add(id(name));
    assert.equal(q.objectives.length, 1);
    const [goal] = q.objectives;
    assert.equal(goal.type, 'justquests:gain_advancement');
    assert.equal(goal.advancement, advancement);
    for (const text of [goal.label, q.title, q.description]) {
      assert.match(text, /[А-ЯЁа-яё]/);
      assert.doesNotMatch(text, /tlr_|sbs_core|\w+:\w+|эпох[а-яё]* 10/i);
    }
    assert.match(q.icon, /^(minecraft|enderitemod):/);
    assert.equal(q.rewards.length, 1);
    assert.equal(q.rewards[0].type, 'justquests:xp');
    assert.ok(q.rewards[0].amount > 0 && q.rewards[0].amount <= 100);
  }
});

test('все ресурсы финала условны, в том числе отметки с предметами и структурами модов', () => {
  const required = [...gate['fabric:load_conditions'][0].values,
    'justquests', 'smithing_progression', 'stellarity', 'enderitemod'];
  for (const entry of [...Object.keys(route).map(quest), ...hidden.map(mark)]) {
    assert.deepEqual(entry['fabric:load_conditions'], [{ condition: 'fabric:all_mods_loaded', values: required }]);
  }
  for (const name of hidden) {
    assert.equal(mark(name).display, undefined);
    assert.equal(mark(name).rewards, undefined);
  }
});

test('достаточно одного ориентира Stellarity, без зачёта центрального острова и без трофеев', () => {
  const location = name => {
    const { visit } = mark(name).criteria;
    assert.equal(visit.trigger, 'minecraft:location');
    assert.equal(visit.conditions.player.type, 'minecraft:location_check');
    const { predicate } = visit.conditions.player;
    assert.equal(predicate.dimension, 'minecraft:the_end');
    return predicate;
  };
  assert.equal(location('islands').biomes, '#stellarity:biomes/all');
  // В Stellarity 6.0.1 Замороженная долина есть в генераторе, но пропущена в biomes/all.
  const islands = mark('islands');
  assert.deepEqual(islands.requirements, [['visit', 'valley']]);
  assert.deepEqual(islands.criteria.valley.conditions.player.predicate, {
    dimension: 'minecraft:the_end', biomes: 'stellarity:frosted_valley',
  });
  assert.deepEqual(location('survey').structures,
    ['stellarity:campsite', 'stellarity:village', 'stellarity:fishing_hut', 'stellarity:desert_ruin']);
  assert.match(quest('survey').description, /необязательно/i);
});

test('добыча треснувшей руды, плавильная печь и один слиток', () => {
  assert.match(read('justquests/quests/era_8/dragon').description, /обработк[аеу] эндерита.*после.*победы/i);
  const { collect } = mark('ore').criteria;
  assert.equal(collect.trigger, 'minecraft:inventory_changed');
  assert.deepEqual(collect.conditions.items, [{ items: 'enderitemod:cracked_enderite_ore' }]);
  assert.match(quest('ore').description, /взрыв/i);
  assert.match(quest('ore').description, /незеритов[а-яё]* кирк/i);
  assert.match(quest('ore').description, /алмазную или незеритовую кирку/);
  assert.match(quest('scrap').description, /плавильн[а-яё]* печ/i);
  assert.match(quest('ingot').description, /4 куска эндеритового лома и 4 алмаза/);
});

test('кузнечный эпилог после слитка принимает одну вещь на выбор и не требует разведку', () => {
  const { collect } = mark('upgrade').criteria;
  assert.equal(collect.trigger, 'minecraft:inventory_changed');
  const bases = ['pickaxe', 'axe', 'shovel', 'hoe', 'sword', 'spear', 'helmet', 'chestplate', 'leggings', 'boots'];
  assert.deepEqual(collect.conditions.items, [{ items: bases.map(base => 'enderitemod:enderite_' + base) }]);
  const { description } = quest('upgrade');
  assert.match(description, /необязательно/i);
  assert.match(description, /шаблон.*город[а-яё]* Края.*не в каждом/i);
  assert.match(description, /Enderite Mod.*Stellarity.*Алтар[ея] Проклятых/);
  assert.match(description, /шаблон, незеритовую кирку и эндеритовый слиток/);
  assert.match(description, /ступен[ьи]/);
  assert.match(quest('ingot').description, /Netherite Pickaxe Upgrade Template, алмазную кирку и Netherforged Core/);
  assert.doesNotMatch(quest('ingot').description, /последний этап/);
});
