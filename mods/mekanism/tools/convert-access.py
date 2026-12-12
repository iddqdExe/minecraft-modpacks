"""Чтение дескрипторов из jar Minecraft 26.3 командой javap из JDK 25."""
import pathlib
import re
import subprocess
import sys

source = pathlib.Path('original/src/main/resources/META-INF/accesstransformer.cfg')
entries = [line.partition('#')[0].split() for line in source.read_text(encoding='utf-8').splitlines()]
entries = [row for row in entries if row]
classes = sorted({row[1] for row in entries if len(row) == 3 and '(' not in row[2]})
descriptions = subprocess.check_output(['javap', '-classpath', sys.argv[1], '-p', '-s', *classes], text=True)
fields = {}
owner = field = None
for line in descriptions.splitlines():
    match = re.match(r'^.*?\b(?:class|interface|enum|record) ([\w$.]+)', line)
    if match:
        owner = match.group(1)
    if line.startswith('  ') and line.endswith(';') and 'descriptor:' not in line:
        field = line.split()[-1].rstrip(';')
    if 'descriptor:' in line:
        fields[owner, field] = line.split()[-1]
output = ['classTweaker v1 official', '', '# Из META-INF/accesstransformer.cfg Mekanism 10.8.0']
for access, clazz, *member in entries:
    path = clazz.replace('.', '/')
    if not member:
        output.append(f'accessible class {path}')
    elif '(' in member[0]:
        name, descriptor = member[0].split('(', 1)
        output.append(f'accessible method {path} {name} ({descriptor}')
        if access.endswith('-f'):
            output.append(f'extendable method {path} {name} ({descriptor}')
    else:
        name = member[0]
        descriptor = fields[clazz, name]
        output.append(f'accessible field {path} {name} {descriptor}')
        if access.endswith('-f'):
            output.append(f'mutable field {path} {name} {descriptor}')
output += ['', '# Поля, доступные через расширения NeoForge',
           'accessible field net/minecraft/world/item/crafting/Ingredient values Lnet/minecraft/core/HolderSet;']
path = pathlib.Path('src/port/resources/mekanism.classtweaker')
path.parent.mkdir(parents=True, exist_ok=True)
path.write_bytes(('\n'.join(output) + '\n').encode())
print(len(entries), path)
