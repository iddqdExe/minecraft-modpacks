import { test } from 'node:test';
import assert from 'node:assert/strict';
import { activeOverlays, missingMods, readManifest } from '../datapack-overlays.mjs';
import { checkItems } from '../datapack-items.mjs';

const condition = (...values) => ({ condition: 'fabric:all_mods_loaded', values });
const core = new Set(['mekanism', 'oritech', 'powah']);
test('Fabric допускает многострочное описание внутри стороннего манифеста', () => {
	const manifest = readManifest('{"description":"строка\nстрока","id":"example","provides":["alias"]}');
	assert.equal(manifest.id, 'example');
	assert.deepEqual(manifest.provides, ['alias']);
	assert.throws(() => readManifest('{"id":}'));
});
const layers = { 'fabric:overlays': { entries: [
	{ directory: 'machines', condition: condition(...core) },
	{ directory: 'heat', condition: condition(...core, 'mekanismgenerators') },
] } };

test('Слои машин и генератора активируются независимо от базовых данных', () => {
	assert.deepEqual(activeOverlays({}, core), []);
	assert.deepEqual(activeOverlays(layers, new Set(['powah', 'oritech'])), []);
	assert.deepEqual(activeOverlays(layers, core), ['machines']);
	assert.deepEqual(activeOverlays(layers, new Set([...core, 'mekanismgenerators'])), ['machines', 'heat']);
});

test('Не принимаем путь за пределами датапака и неизвестное условие слоя', () => {
	const one = entry => activeOverlays({ 'fabric:overlays': { entries: [entry] } }, core);
	for (const directory of ['..', '../escape', 'C:\\mods', '/data', 'a/b']) {
		assert.throws(() => one({ directory, condition: condition('powah') }), /directory/);
	}
	assert.throws(() => one({ directory: 'test', condition: { condition: 'example:unknown' } }), /condition/);
});

test('Отсутствие мода пропускает условный рецепт, не затрагивая удалители и другие условия', () => {
	const conditional = (...conditions) => ({ type: 'mekanism:oxidizing', 'fabric:load_conditions': conditions });
	assert.equal(missingMods(conditional(condition('mekanism')), core), false);
	assert.equal(missingMods(conditional(condition('mekanism')), new Set()), true);
	assert.equal(missingMods(conditional({ condition: 'fabric:false' }), core), false);
	assert.equal(missingMods({ 'fabric:load_conditions': [] }, core), false);
});

test('Проверяем прямые ингредиенты в key и itemInputs, исключая теги', () => {
	const json = { key: { A: 'powah:unknown', B: '#c:ingots/steel' }, itemInputs: ['oritech:unknown'] };
	const errors = checkItems('data/mekanism/recipe/example.json', json, new Set());
	assert.equal(errors.length, 2);
	assert.match(errors.join(), /powah:unknown/);
	assert.match(errors.join(), /oritech:unknown/);
});
