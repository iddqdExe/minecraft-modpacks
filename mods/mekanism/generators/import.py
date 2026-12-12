"""Импорт исходников Generators из того же архива, что и у ядра. Рабочий индекс не меняется."""
import hashlib
import os
from pathlib import Path
import runpy
import subprocess
import sys
import tempfile
import zipfile

module = Path(__file__).resolve().parent
core = runpy.run_path(str(module.parent / 'tools/import-upstream.py'))
roots = ('src/generators/', 'src/datagen/generators/', 'src/datagen/generated/mekanismgenerators/',
         'src/datagen/integration/athena/generators/', 'src/integration/emi/generators/', 'src/integration/jei/generators/')
archive = Path(sys.argv[1])
if hashlib.sha256(archive.read_bytes()).hexdigest() != core['DIGEST']:
    raise ValueError('Ожидался архив ' + core['REV'])
prefix = 'Mekanism-' + core['REV'] + '/'
with zipfile.ZipFile(archive) as source, tempfile.TemporaryDirectory(dir=module.parent / 'build') as tmp:
    files = {s[len(prefix):]: source.read(s) for s in source.namelist()
             if s.startswith(prefix) and not s.endswith('/') and '/.cache/' not in s
             and (s[len(prefix):].startswith(roots) or s[len(prefix):] in ('LICENSE', 'README.md'))}
    # Числовые имена нужны из-за совпадения ry_UA и ry_ua на Windows.
    names = sorted(files)
    paths = []
    for i, name in enumerate(names):
        path = Path(tmp) / str(i)
        path.write_bytes(files[name])
        paths.append(path.as_posix() + '\n')
    git = core['git']
    ids = git('hash-object', '-w', '--no-filters', '--stdin-paths', input=''.join(paths).encode())
    env = dict(os.environ, GIT_INDEX_FILE=str(Path(tmp) / 'index'))
    records = ''.join(f'100644 blob {oid}\t{name}\n' for name, oid in zip(names, ids, strict=True))
    git('-c', 'core.ignorecase=false', 'update-index', '--index-info', input=records.encode(), env=env)
    tree = git('write-tree', env=env)[0]
    manifest = ''.join(f'{hashlib.sha256(files[n]).hexdigest()}  {n}\n' for n in names).encode()
    target = module / 'original.sha256'
    if '--write' in sys.argv:
        target.write_bytes(manifest)
    elif target.read_bytes() != manifest:
        raise ValueError('Изменился состав оригинала')
    print(len(names), sum(map(len, files.values())), tree)
