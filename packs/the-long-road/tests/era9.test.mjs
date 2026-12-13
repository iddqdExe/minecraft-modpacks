// Из корня репозитория: node --test packs/the-long-road/tests/era9.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { before, items, marks, text } from './book-data.mjs';

const root = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = file => JSON.parse(fs.readFileSync(new URL(file + '.json', root), 'utf8'));
const quest = name => ({ description: text('e9/' + name) });
const mark = name => read('advancement/era_9/' + name);

test('эндеритовый финал требует обе детали и не требует разведки, эха и полного комплекта', () => {
  const path = before('e9/finish');
  for (const key of ['e8/gate','e9/islands','e9/template','e9/ingot','e9/base','e9/upgrade','e9/greaves']) assert.ok(path.has(key));
  for (const key of ['e9/survey','e7/echo','e9/full','e9/tool']) assert.ok(!path.has(key));
  assert.deepEqual(items('e9/finish'), ['enderitemod:enderite_chestplate','enderitemod:enderite_leggings']);
  assert.deepEqual(marks('e9/upgrade'), ['sbs_core:era_9/upgrade']);
  assert.deepEqual(items('e9/upgrade'), ['enderitemod:enderite_chestplate']);
});

test('все четыре отметки загружаются с Core RPG и полным набором модов', () => {
  const required = ['mekanism','aether_ii','endrem','mr_true_ending','sbs_core',
    'corerpg_quests','smithing_progression','stellarity','enderitemod'];
  for (const name of ['islands','survey','ore','upgrade']) {
    assert.deepEqual(mark(name)['fabric:load_conditions'], [{ condition: 'fabric:all_mods_loaded', values: required }]);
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
  assert.match(text('e8/dragon'), /обработк[аеу] эндерита.*после.*победы/i);
  const { collect } = mark('ore').criteria;
  assert.equal(collect.trigger, 'minecraft:inventory_changed');
  assert.deepEqual(collect.conditions.items, [{ items: 'enderitemod:cracked_enderite_ore' }]);
  assert.match(quest('ore').description, /взрыв/i);
  assert.match(quest('ore').description, /незеритов[а-яё]* кирк/i);
  assert.match(quest('ore').description, /алмазную или незеритовую кирку/);
  assert.match(quest('scrap').description, /плавильн[а-яё]* печ/i);
  assert.match(quest('ingot').description, /4 куска эндеритового лома и 4 алмаза/);
});

test('общая отметка допускает инструмент, книга требует нагрудник', () => {
  const { collect } = mark('upgrade').criteria;
  assert.equal(collect.trigger, 'minecraft:inventory_changed');
  const bases = ['pickaxe', 'axe', 'shovel', 'hoe', 'sword', 'spear', 'helmet', 'chestplate', 'leggings', 'boots'];
  assert.deepEqual(collect.conditions.items, [{ items: bases.map(base => 'enderitemod:enderite_' + base) }]);
  assert.match(text('e9/template'), /город[а-яё]* Края.*не в каждом.*Enderite Mod.*Stellarity.*Алтар[ея] Проклятых/);
  assert.match(text('e9/upgrade'), /шаблон Enderite Mod, незеритовый нагрудник и эндеритовый слиток/);
  assert.match(text('e9/ingot'), /Netherite Pickaxe Upgrade Template, алмазную кирку и Netherforged Core/);
});
