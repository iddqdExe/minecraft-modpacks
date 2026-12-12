// Исходные данные портов из дерева хаба. Рецепты для графа читаем поверх них в порядке пакетов.
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';
import assert from 'node:assert/strict';

export const core = fileURLToPath(new URL('../../pack/datapacks/sbs-core/', import.meta.url));
const mods = fileURLToPath(new URL('../../../../mods/', import.meta.url));
export const sources = {
  oritech: ['oritech/src/main/resources', 'oritech/src/generated/resources', 'oritech/src/compat/generated/resources'],
  powah: ['powah/src/main/resources', 'powah/src/generated/resources'],
  mekanism: ['mekanism/original/src/main/resources', 'mekanism/original/src/datagen/generated/mekanism'],
  mekanismgenerators: ['mekanism/generators/original/src/datagen/generated/mekanismgenerators'],
};
export const read = file => JSON.parse(readFileSync(file, 'utf8'));
export const metadata = read(join(core, 'pack.mcmeta'));
export const allMods = Object.keys(sources);

export function layers(mods) {
  const entries = metadata['fabric:overlays']?.entries ?? [];
  return entries.filter(({ condition }) => {
    assert.equal(condition.condition, 'fabric:all_mods_loaded');
    return condition.values.every(mod => mods.includes(mod));
  }).map(({ directory }) => join(core, directory));
}

export function portRoots(active) {
  return active.flatMap(mod => sources[mod].map(dir => join(mods, dir)));
}

export function resources(active) {
  return [...portRoots(active), core, ...layers(active)];
}

export function recipe(id, roots = resources(allMods)) {
  const [ns, path] = id.split(':');
  for (const root of roots.toReversed()) {
    const file = join(root, 'data', ns, 'recipe', path + '.json');
    if (existsSync(file)) return read(file);
  }
  assert.fail('Нет рецепта ' + id);
}
