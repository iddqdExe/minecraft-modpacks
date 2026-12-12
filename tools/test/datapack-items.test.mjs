import { test } from 'node:test';
import assert from 'node:assert/strict';
import { checkItems } from '../datapack-items.mjs';

const tag = 'data/ignity/tags/block/needs_igniting.json';
const furnace = 'aether_ii:holystone_furnace';
const known = new Set(['minecraft:furnace']);
const check = (...values) => checkItems(tag, { values }, known);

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
