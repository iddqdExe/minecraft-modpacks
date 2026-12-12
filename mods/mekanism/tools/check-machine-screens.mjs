// Сверяем именно меню блоков. Предметы, снаряжение и Robit вне этой проверки.
import { readFileSync, existsSync } from 'node:fs';
import { strict as assert } from 'node:assert';

const read = path => readFileSync(path, 'utf8');
const core = 'original/src/main/java/mekanism/';
const port = 'src/port/java/mekanism/port/core/client/';
const excluded = new Set(read('tools/client-exclusions.txt').trim().split(/\r?\n/));
const other = new Set([
    'MODULE_TWEAKER', 'DICTIONARY', 'PORTABLE_TELEPORTER', 'SEISMIC_READER', 'QIO_FREQUENCY_SELECT_ITEM',
    'PORTABLE_QIO_DASHBOARD', 'PERSONAL_STORAGE_ITEM', 'MAIN_ROBIT', 'INVENTORY_ROBIT', 'SMELTING_ROBIT',
    'CRAFTING_ROBIT', 'REPAIR_ROBIT'
]);
const types = [...read(core + 'common/registries/MekanismContainerTypes.java')
    .matchAll(/ContainerTypeRegistryObject<.*> (\w+) = CONTAINER_TYPES\./g)].map(m => m[1]).filter(id => !other.has(id));

function screens(source) {
    const result = new Map();
    for (const [, helper, id, gui] of source.matchAll(/register(AdvancedElectric|Electric)?(?:Screen)?\((?:event, )?MekanismContainerTypes\.(\w+)(?:\.value\(\))?(?:, (\w+)::new)?\)/g)) {
        if (other.has(id)) continue;
        assert(!result.has(id), 'Повторная регистрация ' + id);
        result.set(id, gui ?? 'Gui' + helper + 'Machine');
    }
    return result;
}

const expected = screens(read(core + 'client/ClientRegistration.java'));
assert(types.length > 0);
assert.deepEqual([...expected.keys()].sort(), types.sort());
const actual = screens(['MekanismClientFabric', 'MachineScreens'].map(name => port + name + '.java')
    .filter(existsSync).map(read).join('\n'));
let passed = 0;
for (const [id, gui] of expected) {
    const missing = [...excluded].some(file => file.endsWith('/' + gui + '.java'));
    const ok = !missing && actual.get(id) === gui;
    if (ok) passed++;
    console.log([id, gui, actual.get(id) ?? 'нет', missing ? 'исключён' : 'включён', ok ? 'OK' : 'FAIL'].join('\t'));
}
console.log('Совпало ' + passed + '/' + expected.size);
assert.deepEqual(actual, expected);
assert.equal(passed, expected.size);
