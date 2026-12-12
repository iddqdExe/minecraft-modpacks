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
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import { checkItems } from './datapack-items.mjs';
import { activeOverlays, missingMods, readManifest } from './datapack-overlays.mjs';

const OWN_NAMESPACE = 'sbs_core';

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
const knownChemicals = new Set();
const mods = new Set(['minecraft']);
for (const jar of jars) {
	const entries = execFileSync('unzip', ['-Z1', jar], { encoding: 'utf8', maxBuffer: 1 << 28 }).split(/\r?\n/);
	if (entries.includes('fabric.mod.json')) {
		const manifest = readManifest(execFileSync('unzip', ['-p', jar, 'fabric.mod.json'], { encoding: 'utf8' }));
		mods.add(manifest.id);
		for (const alias of manifest.provides ?? []) mods.add(alias);
	}
	for (const entry of entries) {
		if (/^data\/[^/]+\/(recipe|loot_table|advancement)\/.+\.json$/.test(entry)) upstreamData.add(entry);
		const item = /^assets\/([^/]+)\/items\/(.+)\.json$/.exec(entry);
		if (item) knownItems.add(`${item[1]}:${item[2]}`);
		const chemical = /^data\/([^/]+)\/mekanism\/chemical\/(.+)\.json$/.exec(entry);
		if (chemical) knownChemicals.add(`${chemical[1]}:${chemical[2]}`);
	}
}

const errors = [];
let checked = 0;
const ownFiles = new Map(); // путь в датапаке → разобранный JSON

const metadata = join(datapack, 'pack.mcmeta');
const overlays = existsSync(metadata) ? activeOverlays(JSON.parse(readFileSync(metadata, 'utf8')), mods) : [];
const resources = new Map();
for (const layer of ['', ...overlays]) {
	const root = join(datapack, layer);
	if (layer && !existsSync(join(root, 'data'))) errors.push(`ERROR ${layer}: missing overlay data`);
	for (const file of listJson(join(root, 'data'))) {
		resources.set(relative(root, file).split('\\').join('/'), file);
	}
}
for (const [rel, file] of resources) {
	checked++;
	let json;
	try {
		json = JSON.parse(readFileSync(file, 'utf8'));
	} catch (e) {
		errors.push(`ERROR ${rel}: invalid json (${e.message})`);
		continue;
	}
	if (!isRemover(json) && missingMods(json, mods)) continue;
	ownFiles.set(rel, json);
	const override = /^data\/([^/]+)\/(recipe|loot_table|advancement)\/.+\.json$/.exec(rel);
	if (override && override[1] !== OWN_NAMESPACE && !upstreamData.has(rel)) {
		errors.push(`ERROR ${rel}: override target missing (нет такого файла ни в одном jar)`);
	}
	if (isRemover(json)) continue;
	errors.push(...checkItems(rel, json, knownItems, knownChemicals));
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
