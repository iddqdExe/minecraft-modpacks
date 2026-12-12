"""Фильтр ZIP с GitHub. Индекс временный, текущая ветка и рабочее дерево не меняются."""
import argparse
import hashlib
import pathlib
import subprocess
import os
import tempfile
import zipfile

REV = '376915142d5d18596127dcb0a3e1f656e1b26e17'
DIGEST = '1ff11e46e9497e475b3436d8f3ba4a7e6b9cbf7a0fe53b264cb168385851f4f8'
ROOTS = ('src/api/', 'src/main/', 'src/datagen/generated/mekanism/', 'src/datagen/main/',
         'src/test/', 'src/gameTest/')
MODULE = pathlib.Path(__file__).resolve().parents[1]


def include(path):
    if path in ('LICENSE', 'README.md'):
        return True
    parts = pathlib.PurePosixPath(path).parts
    return (path.startswith(ROOTS) and '..' not in parts and '.cache' not in parts
            and not any(part.endswith('-compat') for part in parts))


def git(*args, **kwargs):
    return subprocess.check_output(['git', *args], cwd=MODULE, **kwargs).decode().splitlines()


def run():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('archive', type=pathlib.Path)
    parser.add_argument('--tree', action='store_true', help='Записать объекты Git без создания коммита')
    parser.add_argument('--write', action='store_true', help='Создать tools/original.sha256')
    args = parser.parse_args()
    digest = hashlib.sha256(args.archive.read_bytes()).hexdigest()
    if digest != DIGEST:
        raise ValueError(f'Архив не совпадает с проверенным срезом {REV}: {digest}')
    prefix = f'Mekanism-{REV}/'
    with zipfile.ZipFile(args.archive) as source:
        entries = {item.filename[len(prefix):]: item for item in source.infolist()
                   if not item.is_dir() and item.filename.startswith(prefix)
                   and include(item.filename[len(prefix):])}
        size = sum(item.file_size for item in entries.values())
        print(f'{len(entries)} files, {size} bytes')
        if size > 45 * 1024 * 1024:
            raise ValueError('Превышен согласованный размер импорта')
        if not all(any(name.startswith(root) for name in entries) for root in ROOTS):
            raise ValueError('Отсутствует часть снимка')
        names = sorted(entries)
        manifest = ''.join(f'{hashlib.sha256(source.read(entries[name])).hexdigest()}  {name}\n'
                           for name in names).encode()
        target = MODULE / 'tools/original.sha256'
        if args.write:
            target.write_bytes(manifest)
        elif target.read_bytes() != manifest:
            raise ValueError('Состав импорта изменился')
        if args.tree:
            # build/reference — распакованный архив. Не применять autocrlf или фильтры из хаба.
            paths = [MODULE / 'build/reference' / name for name in names]
            if any(path.read_bytes() != source.read(entries[name]) for name, path in zip(names, paths)):
                raise ValueError('Распакованный эталон отличается от архива')
            ids = git('hash-object', '-w', '--no-filters', '--stdin-paths',
                      input=''.join(path.as_posix() + '\n' for path in paths).encode())
            with tempfile.TemporaryDirectory(dir=MODULE / 'build') as temp:
                env = dict(os.environ, GIT_INDEX_FILE=str(pathlib.Path(temp) / 'index'))
                records = ''.join(f'100644 blob {oid}\t{name}\n' for name, oid in zip(names, ids, strict=True))
                git('update-index', '--index-info', input=records.encode(), env=env)
                print(git('write-tree', env=env)[0])


if __name__ == '__main__':
    run()
