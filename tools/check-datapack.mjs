#!/usr/bin/env node
// Проверка датапака сборки по jar модов и ванили.
//   1) каждый JSON парсится;
//   2) переопределённый рецепт или таблица добычи (data/<ns>/recipe|loot_table/..., ns ≠ sbs_core) перекрывает
//      файл, который есть в каком-то jar, — иначе мод переименовал рецепт и наше правило молча не действует;
//   3) каждый упомянутый предмет существует (assets/<ns>/items/<id>.json в каком-то jar);
//   4) убранный рецепт (файл-удалитель) убран вместе со своим рецептным достижением
//      data/<ns>/advancement/recipes/<группа>/<рецепт>.json: в 26.3 рецепты и достижения — реестры,
//      и ссылка из достижения на убранный рецепт ломает загрузку мира («Unbound values»).
// Запуск: node tools/check-datapack.mjs <датапак> <папка mods> <jar ванили> [доп. jar...]
// Jar читаются через unzip (есть в Git Bash). Вложенные jar не разбираются.
import { execFileSync } from 'node:child_process';
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

const OWN_NAMESPACE = 'sbs_core';
const ITEM_KEYS = new Set(['id', 'name', 'item', 'ingredient', 'ingredients']);
const ID_PATTERN = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;

const [datapack, modsDir, vanillaJar, ...extraJars] = process.argv.slice(2);
if (!datapack || !modsDir || !vanillaJar) {
	console.error('usage: node tools/check-datapack.mjs <датапак> <папка mods> <jar ванили> [доп. jar...]');
	process.exit(2);
}

const jars = [
	vanillaJar,
	...readdirSync(modsDir).filter((f) => f.endsWith('.jar')).map((f) => join(modsDir, f)),
	...extraJars,
];
const upstreamData = new Set();
const knownItems = new Set();
for (const jar of jars) {
	const entries = execFileSync('unzip', ['-Z1', jar], { encoding: 'utf8', maxBuffer: 1 << 28 }).split(/\r?\n/);
	for (const entry of entries) {
		if (/^data\/[^/]+\/(recipe|loot_table|advancement)\/.+\.json$/.test(entry)) upstreamData.add(entry);
		const item = /^assets\/([^/]+)\/items\/(.+)\.json$/.exec(entry);
		if (item) knownItems.add(`${item[1]}:${item[2]}`);
	}
}

const errors = [];
let checked = 0;
const ownFiles = new Map(); // путь в датапаке → разобранный JSON

for (const file of listJson(join(datapack, 'data'))) {
	const rel = relative(datapack, file).split('\\').join('/');
	checked++;
	let json;
	try {
		json = JSON.parse(readFileSync(file, 'utf8'));
	} catch (e) {
		errors.push(`ERROR ${rel}: invalid json (${e.message})`);
		continue;
	}
	ownFiles.set(rel, json);
	const override = /^data\/([^/]+)\/(recipe|loot_table|advancement)\/.+\.json$/.exec(rel);
	if (override && override[1] !== OWN_NAMESPACE && !upstreamData.has(rel)) {
		errors.push(`ERROR ${rel}: override target missing (нет такого файла ни в одном jar)`);
	}
	if (isRemover(json)) continue;
	for (const id of referencedItems(json, null, null)) {
		if (!knownItems.has(id)) errors.push(`ERROR ${rel}: unknown item ${id}`);
	}
}

for (const [rel, json] of ownFiles) {
	const removed = /^data\/([^/]+)\/recipe\/(.+)\.json$/.exec(rel);
	if (!removed || !isRemover(json)) continue;
	const [, ns, path] = removed;
	const prefix = `data/${ns}/advancement/recipes/`;
	for (const adv of upstreamData) {
		const rest = adv.startsWith(prefix) ? adv.slice(prefix.length) : '';
		const isItsAdvancement = rest.slice(rest.indexOf('/') + 1) === `${path}.json` && rest.indexOf('/') > 0;
		if (isItsAdvancement && !isRemover(ownFiles.get(adv))) {
			errors.push(`ERROR ${rel}: recipe advancement still references ${ns}:${path} (${adv} — убрать тоже)`);
		}
	}
}

for (const line of errors) console.log(line);
if (errors.length > 0) {
	console.log(`FAILED ${errors.length} errors`);
	process.exit(1);
}
console.log(`OK ${checked} files`);

function listJson(dir) {
	let out = [];
	let names;
	try {
		names = readdirSync(dir);
	} catch {
		return out;
	}
	for (const name of names) {
		const path = join(dir, name);
		if (statSync(path).isDirectory()) out = out.concat(listJson(path));
		else if (name.endsWith('.json')) out.push(path);
	}
	return out;
}

/** Файл-удалитель: только условие загрузки Fabric, рецепт выключен. */
function isRemover(json) {
	return json && typeof json === 'object' && !Array.isArray(json)
		&& Object.keys(json).length === 1 && 'fabric:load_conditions' in json;
}

/** Id предметов под ключами ITEM_KEYS; поддеревья жидкостей и имена тегов пропускаем. */
function referencedItems(node, parent, parentKey) {
	const found = [];
	if (Array.isArray(node)) {
		for (const child of node) found.push(...referencedItems(child, parent, parentKey));
		return found;
	}
	if (typeof node === 'string') {
		const isTagName = parentKey === 'name' && parent && parent.type === 'minecraft:tag';
		if (ITEM_KEYS.has(parentKey) && !isTagName && !node.startsWith('#') && ID_PATTERN.test(node)) found.push(node);
		return found;
	}
	if (node && typeof node === 'object') {
		for (const [key, value] of Object.entries(node)) {
			if (/fluid/.test(key)) continue;
			found.push(...referencedItems(value, node, key));
		}
	}
	return found;
}
