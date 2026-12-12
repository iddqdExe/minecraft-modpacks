// Сохраняем исходники в original. Точки входа Fabric и адаптированные копии живут только в build.
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, mkdirSync, writeFileSync } from 'node:fs';
import { join, dirname } from 'node:path';

const root = 'original/src/gameTest/java';
const output = 'build/generated/upstreamGames/java';
const packagePath = 'mekanism/port/testframework/';
const annotations = /^    @GameTest(?:\((.*)\))?\n((?:    @EmptyTemplate[^\n]*\n)?    @TestHolder\([\s\S]*?\)\n)    public static void (\w+)\(final (\w+) \w+(, final RegistrationHelper reg)?\) \{/gm;
const tests = new Map();
const templates = new Map();
const registrations = [];
const methods = [];
const snake = name => name.replace(/([a-z0-9])([A-Z])/g, '$1_$2').toLowerCase();
function save(path, text) {
  const full = join(output, path);
  mkdirSync(dirname(full), { recursive: true });
  writeFileSync(full, text);
}
function adapt(path) {
  let src = readFileSync(join(root, path), 'utf8').replaceAll('\r\n', '\n');
  const owner = path.slice(0, -5).replaceAll('/', '.');
  // Названные структуры сохраняют отложенное создание и NBT.
  for (const [, key, name] of src.matchAll(/private static final String (\w+) = MekanismTests.MODID \+ ":(\w+)";/g)) {
    const field = src.match(new RegExp('@RegisterStructureTemplate\\(' + key + '\\)\\s+public static final Supplier<StructureTemplate> (\\w+)'));
    assert(field && !templates.has(key), key);
    templates.set(key, 'mekanismtests:' + name);
    registrations.push('        DynamicTest.install(server, "mekanismtests:' + name + '", ' + owner + '.' + field[1] + '.get());');
  }

  src = src.replace(annotations, (signature, args = '', meta, method, helper, reg, offset) => {
    const bodyText = src.slice(offset + signature.length).split('\n    }', 1)[0];
    assert(!tests.has(method), 'Повторяющийся тест ' + method);
    tests.set(method, owner);
    const options = Object.fromEntries(args ? args.split(', ').map(s => s.split(' = ')) : []);
    for (const key of Object.keys(options)) assert(['setupTicks', 'timeoutTicks', 'template', 'batch'].includes(key), key);
    const dynamic = helper === 'DynamicTest';
    const name = snake(method);
    let structure = 'mekanismtests:' + name;
    if (options.template) {
      structure = templates.get(options.template);
      assert(structure, options.template);
    } else if (meta.includes('@EmptyTemplate') && !bodyText.includes('test.registerGameTestTemplate(')) {
      const size = meta.match(/@EmptyTemplate\("([\dx]+)"\)/)?.[1] ?? '3x3x3';
      structure = 'mekanismtests:empty_' + size;
      if (!templates.has(structure)) {
        templates.set(structure, structure);
        registrations.push('        DynamicTest.install(server, "' + structure + '", StructureTemplateBuilder.withSize('
          + size.split('x').join(', ') + ').build());');
      }
    } else assert(dynamic, 'Нет структуры ' + method);

    const settings = ['structure = "' + structure + '"'];
    // У NeoForge testframework 26.3.0.119 по умолчанию 100 тиков, у Fabric 20.
    settings.push('maxTicks = ' + (options.timeoutTicks ?? 100));
    if (options.setupTicks) settings.push('setupTicks = ' + options.setupTicks);
    if (options.batch) settings.push('environment = "mekanismtests:batch_' + JSON.parse(options.batch) + '"');
    let body;
    if (dynamic) {
      const extra = reg ? ', new RegistrationHelper("mekanismtests_' + name + '")' : '';
      registrations.push('        dynamic.put("' + method + '", DynamicTest.prepare(server, "' + structure + '", test -> '
        + owner + '.' + method + '(test' + extra + ')));');
      body = 'dynamic.get("' + method + '").run(info);';
    } else {
      body = owner + '.' + method + '(new ' + helper + '(info));';
    }
    methods.push('    @GameTest(' + settings.join(', ') + ')\n    public void ' + method + '(GameTestHelper context) {\n'
      + '        var info = ((TestAccess) context).mekanismtests$info();\n        ' + body + '\n    }\n');
    return meta + signature.slice(signature.indexOf('    public static void '));
  });
  assert(!src.includes('@GameTest'), 'Не разобраны тесты ' + path);
  src = src
    .replace(/^import (?:net\.neoforged\.testframework\.(?:annotation\.RegisterStructureTemplate|gametest\.GameTest)|mekanism\.common\.tests\.MekanismTests);\n/gm, '')
    .replaceAll(/import net\.neoforged\.testframework\.(?:gametest\.|registration\.|annotation\.)?(\w+);/g, 'import mekanism.port.testframework.$1;')
    .replaceAll('import net.neoforged.neoforge.', 'import mekanism.port.neo.')
    .replaceAll('MekanismTests.MODID', '"mekanismtests"')
    .replace(/^\s*@RegisterStructureTemplate\([^\n]*\)\n/gm, '\n')
    .replaceAll('startSequence()', 'sequence()')
    .replaceAll('ChunkEvent<LevelChunk>', 'ChunkEvent')
    .replaceAll('.keyOrNull()', '.unwrapKey().orElse(null)')
    .replaceAll('ItemTags.create(Identifier.', 'TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.')
    .replaceAll('BlockTags.create(Identifier.', 'TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.')
    .replaceAll('flame.setData(MekanismAttachmentTypes.FLAMETHROWER_MODE, mode);',
      'MekanismAttachmentTypes.FLAMETHROWER_MODE.get().setData(flame, mode);')
    .replaceAll(/(\.(?:get|set|getOrDefault)\(MekanismDataComponents\.\w+)(?=[,)])/g, '$1.get()')
    .replaceAll(/(\w+\.getComponentsPatch\(\))\.isPatched\(/g, 'mekanism.port.testframework.ExtendedGameTestHelper.isPatched($1, ')
    .replaceAll('test.eventListeners().forge().addListener((final ChunkEvent.Load', 'test.listen(ChunkEvent.Load.class, (final ChunkEvent.Load')
    .replaceAll('test.eventListeners().forge().addListener((final ChunkEvent.Unload', 'test.listen(ChunkEvent.Unload.class, (final ChunkEvent.Unload')
    .replaceAll('distanceManager.getChunk(', '((mekanism.port.testframework.mixin.DistanceAccess) distanceManager).mekanismtests$getChunk(')
    .replaceAll('distanceManager.updateChunkScheduling(', '((mekanism.port.testframework.mixin.DistanceAccess) distanceManager).mekanismtests$update(')
    .replaceAll('distanceManager.chunksToUpdateFutures', '((mekanism.port.testframework.mixin.DistanceAccess) distanceManager).mekanismtests$pending()')
    .replaceAll('chunkMap.processUnloads(', '((mekanism.port.testframework.mixin.ChunkMapAccess) chunkMap).mekanismtests$processUnloads(');
  if (src.includes('reg.addClientProvider')) {
    // Готовые данные авторов включаются в тестовый мод напрямую.
    assert(['MissingTagsTest.java', 'MissingBioFuelRecipeTest.java'].some(n => path.endsWith(n)));
    src = src.replace(/^import mekanism\.port\.neo\.common\.data\.\w+;\n/gm, '')
      .replace(/        reg\.addClientProvider[\s\S]*?^        }\)\);\n/m, '');
  }
  if (path.endsWith('/ItemPropertiesTest.java')) {
    assert(readFileSync('tools/upstream-test-exclusions.tsv', 'utf8').includes('validateSideConfigs#GeneratorsBlocks'));
    src = src.replace('import mekanism.generators.common.registries.GeneratorsBlocks;\n', '')
      .replace('            validateSideConfigs(helper, GeneratorsBlocks.BLOCKS.getPrimaryEntries());\n', '');
    assert(src.includes('validateSideConfigs(helper, MekanismBlocks.BLOCKS.getPrimaryEntries());'));
  }
  save(path, src);
}
const paths = readdirSync(root, {recursive: true}).map(p => p.replaceAll('\\', '/')).sort();
for (const path of paths) {
  if (path.endsWith('.java') && !path.endsWith('/MekanismTests.java')) adapt(path);
}
assert.equal(tests.size, 71);
save(packagePath + 'UpstreamGameTests.java', [
  'package mekanism.port.testframework;', '',
  'import java.util.HashMap;',
  'import java.util.Map;',
  'import mekanism.common.tests.helpers.*;',
  'import mekanism.port.testframework.mixin.TestAccess;',
  'import net.fabricmc.api.ModInitializer;',
  'import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;',
  'import net.fabricmc.fabric.api.gametest.v1.GameTest;',
  'import net.minecraft.SharedConstants;',
  'import net.minecraft.gametest.framework.GameTestHelper;',
  'import net.minecraft.server.MinecraftServer;', '',
  'public final class UpstreamGameTests implements ModInitializer {',
  '    private static final Map<String, DynamicTest> dynamic = new HashMap<>();', '',
  '    @Override public void onInitialize() {',
  '        var phase = net.minecraft.resources.Identifier.parse("mekanismtests:templates");',
  '        ServerLifecycleEvents.SERVER_STARTING.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, phase);',
  '        ServerLifecycleEvents.SERVER_STARTING.register(phase, UpstreamGameTests::setup);',
  '    }', '',
  '    private static void setup(MinecraftServer server) {',
  ...registrations, '    }', '', ...methods, '}', ''
].join('\n'));
writeFileSync('build/generated/upstreamGames/methods.tsv', [...tests].map(([m, c]) => c + '\t' + m).join('\n') + '\n');
writeFileSync('build/generated/upstreamGames/ids.txt', [...tests.keys()].map(name =>
  'mekanism_gametest:upstream_game_tests_' + snake(name)).join('\n') + '\n');
console.log('Mekanism upstream GameTest — ' + tests.size);
