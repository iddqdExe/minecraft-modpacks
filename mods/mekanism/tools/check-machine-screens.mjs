// Сверяем именно меню блоков. Предметы, снаряжение и Robit вне этой проверки.
import { existsSync, readFileSync, readdirSync } from 'node:fs';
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

// Сопоставляем с фактическими типами меню и классами уже открытых экранов.
if (process.argv[2]) {
    const log = read(process.argv[2]);
    assert.match(log, /Using graphics backend Vulkan/);
    assert.match(log, /BUILD SUCCESSFUL/);
    const directory = 'build/gametest/screens/screenshots/';
    const images = readdirSync(directory);
    const runs = {before: new Map(), after: new Map()};
    for (const [, phase, block, type, gui, state] of log.matchAll(/MekUI OK (before|after) (\w+) (\w+) (\w+) ([\w-]+)/g)) {
        const id = type === 'sps_casing' ? 'SPS' : type.toUpperCase();
        assert.equal(gui, expected.get(id), block);
        assert(!runs[phase].has(block), 'Повтор ' + block);
        runs[phase].set(block, {id, gui, state});
        const frames = images.filter(name => name.endsWith('_' + phase + '_' + block + '.png'));
        assert.equal(frames.length, 1, 'Нужен один снимок ' + phase + ' ' + block);
        const [file] = frames;
        const png = readFileSync(directory + file);
        assert.equal(png.readUInt32BE(), 0x89504e47);
        assert.equal(png.readUInt32BE(16), 1060);
        assert.equal(png.readUInt32BE(20), 640);
        console.log([phase, id, gui, state, file].join('\t'));
    }
    assert.deepEqual(runs.before, runs.after);
    assert.deepEqual(new Set([...runs.after.values()].map(row => row.id)), new Set(types));
    for (const block of ['basic_smelting_factory', 'advanced_infusing_factory', 'elite_purifying_factory', 'ultimate_injecting_factory']) {
        assert.equal(runs.after.get(block)?.id, 'FACTORY', block);
        assert.equal(runs.after.get(block).state, 'true', block);
    }
    for (const block of ['personal_chest', 'personal_barrel']) {
        assert.equal(runs.after.get(block)?.id, 'PERSONAL_STORAGE_BLOCK', block);
    }
    assert.equal(runs.after.get('resistive_heater')?.state, '731');
    console.log('До и после /reload — ' + types.length + ' меню, вариантов ' + runs.after.size);
}
