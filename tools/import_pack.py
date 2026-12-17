"""Сверка архива RC11 с каталогом packs/the-long-road/pack из тега релиза."""
from hashlib import sha256
import json
from pathlib import Path
import sys
import tomllib
from zipfile import ZipFile

ASSETS = Path(__file__).resolve().parents[1] / 'assets'
DIGEST = '23223cbde9eeb3408fd811a2b05bb47da8a99af362b5bfb0e813cc7f3bd899ab'
# Порядок нужен для совместимости ссылок ?eyes= и цветов открытки.
EYES = {
    'exotic': 'exotic', 'wither': 'wither', 'guardian': 'guardian', 'magical': 'raid',
    'cold': 'field', 'lost': 'field', 'rogue': 'field', 'evil': 'industry',
    'corrupted': 'industry', 'cryptic': 'industry', 'black': 'industry',
    'witch': 'adventure', 'old': 'field', 'nether': 'adventure',
    'undead': 'adventure', 'cursed': 'adventure'
}
GROUPS = {
    'Выживание': 'primity ignity smithing-progression sbs-core core-rpg-quests-engine assorted-chests assorted-level-upgrades',
    'Техника': 'create-fly powah oritech mekanism mekanism-generators',
    'Мир': 'aether_ii endrem enderite-mod true-ending stellarity tectonic terralith towns-and-towers moogs-voyager-structures explorify dungeons-and-taverns',
    'Интерфейс': 'essential appleskin jade jei mouse-tweaks better-advancements advancement-plaques modmenu polymorph_plus',
    'Графика': 'aetherium-vulkan-shader-mod sodium entity-model-features entitytexturefeatures not-enough-animations punchy-fpa lambdynamiclights',
    'Оптимизация': 'c2me-fabric lithium ferrite-core entityculling dynamic-fps chunky clumps spark scalablelux',
    'Системные': 'architectury-api assorted-lib athena-ctm cloth-config cristel-lib fabric-api fabric-language-kotlin forge-config-api-port geckolib globalpacks iceberg lithostitched loot-table-modifier mezzconfig modpacks-compat monkeylib538 moogs-structure-lib placeholder-api reliable-recipes reliable-remover yacl nitrogen_internals cumulus_menus'
}


def read_mods(pack, archive):
    files = json.loads(archive.read('modrinth.index.json'))['files']
    indexed = {f['path'][5:]: f for f in files if f['path'].startswith('mods/')}
    manual = {'smithing-progression': 9247418, 'aetherium-vulkan-shader-mod': 9946648}
    mods = {}
    for path in (pack / 'mods').glob('*.pw.toml'):
        key = path.name.removesuffix('.pw.toml')
        mod = tomllib.loads(path.read_text(encoding='utf8'))
        jar = mod['filename']
        if key in manual:
            assert mod['update']['curseforge']['file-id'] == manual[key]
            source = 'Вручную'
        else:
            file = indexed.pop(jar)
            algorithm = mod['download']['hash-format']
            if algorithm in file['hashes']:
                assert file['hashes'][algorithm] == mod['download']['hash'], jar
            source = 'Импорт'
        mods[key] = (mod['name'].replace(' 🔍', ''), jar, source)
    assert not indexed, indexed
    for path in archive.namelist():
        if path.endswith('.jar') and '/mods/' in path:
            jar = Path(path).name
            key = jar.split('-')[0]
            name = {'aether_ii': 'Aether II (Fabric)', 'nitrogen_internals': 'Nitrogen',
                    'cumulus_menus': 'Cumulus'}[key]
            mods[key] = (name, jar, 'В архиве')
    rows = [[*mods.pop(key), group] for group, keys in GROUPS.items() for key in keys.split()]
    assert not mods and len(rows) == 71
    return rows


def read_book(pack, archive):
    chapters = []
    for i in range(10):
        path = f'config/corerpg_quests/book/chapters/era_{i}.json'
        chapter = json.loads(archive.read('overrides/' + path))
        assert chapter == json.loads((pack / path).read_bytes())
        chapters.append(chapter['quests'])
    ids = {q['id'] for chapter in chapters for q in chapter}
    book = []
    for i, chapter in enumerate(chapters):
        rows = []
        for q in chapter:
            assert q['id'].startswith(f'e{i}/') and set(q['dependencies']) <= ids
            xp = sum(r.get('xp', 0) for r in q['rewards'])
            rows.append([q['id'][3:], q['title'], '\n\n'.join(q['description']),
                         [d[1:] for d in q['dependencies']], q.get('shape') == 'hexagon',
                         [t['title'] for t in q['tasks']], xp])
        book.append(rows)
    assert len(ids) == sum(map(len, book)) == 162
    assert sum(q[4] for rows in book for q in rows) == 56
    assert sum(len(q[3]) for rows in book for q in rows) == 201
    assert [sum(q[6] for rows in book for q in rows if q[4] == optional)
            for optional in (False, True)] == [5345, 1519]
    assert all(any(q[0] == ('finish' if i == 9 else 'gate') for q in rows)
               for i, rows in enumerate(book))
    quests = {q['id'][3:]: q for q in chapters[8]}
    eyes = []
    for name, key in EYES.items():
        q = quests[key]
        task, = [t for t in q['tasks'] if t['advancement'] == 'sbs_core:era_8/' + name + '_eye']
        title = task['title']
        hint = None  # Для четырёх обязательных побед есть короткие инструкции в app.js.
        if len(q['tasks']) > 1:
            line, = [d for d in q['description'] if d.startswith(title)]
            hint = line.split('. ', 1)[1]
        eyes.append([name + '_eye', title, hint])
    return book, eyes


if __name__ == '__main__':
    mrpack, pack = map(Path, sys.argv[1:])
    if sha256(mrpack.read_bytes()).hexdigest() != DIGEST:
        raise ValueError('Ожидается оригинальный архив The Long Road RC11')
    shader, = (pack / 'shaderpacks').glob('*.pw.toml')
    assert tomllib.loads(shader.read_text(encoding='utf8'))['update']['curseforge']['file-id'] == 10142766
    with ZipFile(mrpack) as archive:
        mods = read_mods(pack, archive)
        book, eyes = read_book(pack, archive)
    for name, data in [('mods', mods), ('quests', book), ('eyes', eyes)]:
        (ASSETS / f'{name}.json').write_text(
            json.dumps(data, ensure_ascii=False, indent=1) + '\n', encoding='utf8', newline='\n')
        print(name, len(data))
