import { test } from 'node:test';
import assert from 'node:assert/strict';
import { checkItems } from '../datapack-items.mjs';

const tag = 'data/ignity/tags/block/needs_igniting.json';
const furnace = 'aether_ii:holystone_furnace';
const known = new Set(['minecraft:furnace']);
const check = (...values) => checkItems(tag, { values }, known);

test('Идентификаторы в теге функций проверяются без поиска в реестре предметов', () => {
	const load = values => checkItems('data/minecraft/tags/function/load.json', { values }, known);
	assert.deepEqual(load(['sbs_core:load', { id: 'sbs_core:dragon/load', required: false }]), []);
	assert.match(load([{ id: 'sbs_core:Bad ID', required: false }])[0], /invalid tag entry/);
	assert.match(load([{ id: 'sbs_core:dragon/load', required: 'false' }])[0], /invalid tag entry/);
	assert.match(check({ id: 'sbs_core:dragon/load' })[0], /unknown item/);
});

test('Отсутствующий мод допустим для необязательного блока в теге', () => {
	assert.deepEqual(check({ id: furnace, required: false }, 'minecraft:furnace'), []);
});

test('Тег проверяет обязательные блоки в обеих формах записи', () => {
	const errors = check({ id: furnace, required: true }, { id: furnace }, furnace);
	assert.equal(errors.length, 3);
	assert.ok(errors.every(line => line.includes(furnace)));
});

test('В необязательном блоке видны ошибки формата и опечатки установленных модов', () => {
	assert.equal(check({ id: 'aether_ii:Bad ID', required: false }).length, 1);
	assert.equal(check({ id: 'minecraft:furnac', required: false }).length, 1);
	assert.equal(check({ id: furnace, required: 'false' }).length, 1);
	assert.equal(check({ id: 'minecraft:furnace', required: 'false' }).length, 1);
	assert.deepEqual(check({ id: 'furnace', required: false }), []);
	assert.deepEqual(check('#minecraft:logs', { id: '#example:logs', required: false }), []);
});

test('Поле required не отключает проверку результата рецепта', () => {
	const json = { result: { id: furnace, required: false } };
	assert.equal(checkItems('data/sbs_core/recipe/test.json', json, known).length, 1);
});

const recipe = 'data/mekanism/recipe/example.json';
const items = new Set(['mekanism:dust_diamond', 'minecraft:iron_ore', 'mekanism:crystal_iron']);
const chemicals = new Set(['mekanism:diamond', 'mekanism:sulfuric_acid', 'mekanism:dirty_iron']);

test('Конверсия и окисление алмазной пыли возвращают химикат', () => {
	for (const type of ['mekanism:chemical_conversion', 'mekanism:oxidizing']) {
		const json = { type, input: { count: 1, ingredient: 'mekanism:dust_diamond' },
			output: { amount: 10, id: 'mekanism:diamond' } };
		assert.deepEqual(checkItems(recipe, json, items, chemicals), []);
		json.output.id = 'mekanism:dust_diamond';
		assert.match(checkItems(recipe, json, items, chemicals)[0], /unknown chemical mekanism:dust_diamond/);
	}
});

test('Линия ×5 различает предметы, химикаты и рецепты других модов', () => {
	const json = { type: 'mekanism:dissolution', item_input: { count: 1, ingredient: 'minecraft:iron_ore' },
		chemical_input: { amount: 1, ingredient: 'mekanism:sulfuric_acid' },
		output: { amount: 1000, id: 'mekanism:dirty_iron' } };
	assert.deepEqual(checkItems(recipe, json, items, chemicals), []);
	json.item_input.ingredient = 'mekanism:diamond';
	json.chemical_input.ingredient = 'minecraft:iron_ore';
	const errors = checkItems(recipe, json, items, chemicals);
	assert.equal(errors.length, 2);
	assert.match(errors.join(), /unknown item mekanism:diamond/);
	assert.match(errors.join(), /unknown chemical minecraft:iron_ore/);
	const crystal = { type: 'mekanism:crystallizing', input: { amount: 200, ingredient: 'mekanism:dirty_iron' },
		output: { id: 'mekanism:crystal_iron' } };
	assert.deepEqual(checkItems(recipe, crystal, items, chemicals), []);
	assert.equal(checkItems(recipe, { ...crystal, type: 'example:crystallizing' }, items, chemicals).length, 1);
});
