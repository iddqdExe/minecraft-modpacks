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
        # NeoForge добавляет списку целей аргумент метода, у Minecraft 26.3 этого аргумента нет.
        if path == 'net/minecraft/world/level/ServerExplosion' and name == 'hurtEntities':
            descriptor = ')V'
        descriptor = descriptor.replace('Ljava.lang.String;', 'Ljava/lang/String;')
        # Для переопределения private-метода классом VirtualSlotContainerScreen нужен protected non-final.
        if path.endswith('/RecipeBookComponent') and name in {'getXOrigin', 'getYOrigin', 'updateTabs', 'tryPlaceRecipe'}:
            output.append(f'extendable method {path} {name} ({descriptor}')
            continue
        if path.endswith('/AbstractContainerScreen') and name in {
                'extractSlotHighlightBack', 'extractSlotHighlightFront', 'getHoveredSlot', 'isHovering'}:
            output.append(f'extendable method {path} {name} ({descriptor}')
            continue
        output.append(f'accessible method {path} {name} ({descriptor}')
        if access.endswith('-f'):
            output.append(f'extendable method {path} {name} ({descriptor}')
    else:
        name = member[0]
        descriptor = fields[clazz, name]
        output.append(f'accessible field {path} {name} {descriptor}')
        if access.endswith('-f'):
            output.append(f'mutable field {path} {name} {descriptor}')
output += ['', '# Поля и методы, доступные через расширения NeoForge',
           'accessible method net/minecraft/world/level/block/Block popExperience (Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;I)V',
           'accessible method net/minecraft/resources/Identifier validNamespaceChar (C)Z',
           'accessible class net/minecraft/world/level/biome/Biome$ClimateSettings',
           'accessible field net/minecraft/world/level/biome/Biome climateSettings Lnet/minecraft/world/level/biome/Biome$ClimateSettings;',
           'accessible method net/minecraft/core/cauldron/CauldronInteraction$Dispatcher put (Lnet/minecraft/tags/TagKey;Lnet/minecraft/core/cauldron/CauldronInteraction;)V',
           'accessible class net/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack',
           'accessible field net/minecraft/client/gui/GuiGraphicsExtractor scissorStack Lnet/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack;',
           'accessible field net/minecraft/client/gui/GuiGraphicsExtractor guiRenderState Lnet/minecraft/client/renderer/state/gui/GuiRenderState;',
           'accessible field net/minecraft/client/renderer/texture/SpriteContents originalImage Lcom/mojang/blaze3d/platform/NativeImage;',
           'accessible method net/minecraft/client/gui/screens/recipebook/GhostSlots setResult (Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/util/context/ContextMap;Lnet/minecraft/world/item/crafting/display/SlotDisplay;)V',
           'accessible method net/minecraft/client/gui/screens/recipebook/GhostSlots setInput (Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/util/context/ContextMap;Lnet/minecraft/world/item/crafting/display/SlotDisplay;)V',
           'accessible method net/minecraft/server/MinecraftServer haveTime ()Z',
           'accessible method net/minecraft/client/renderer/RenderPipelines register (Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;',
           'accessible method net/minecraft/client/renderer/RenderPipelines register (Lnet/minecraft/client/renderer/oit/OitPipelineSet;)Lnet/minecraft/client/renderer/oit/OitPipelineSet;',
           'accessible field net/minecraft/commands/CommandSourceStack source Lnet/minecraft/commands/CommandSource;',
           'accessible method net/minecraft/world/entity/player/Player closeContainer ()V',
           'accessible field net/minecraft/client/gui/screens/Screen renderables Ljava/util/List;',
           'accessible method net/minecraft/world/entity/SpawnPlacements register (Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/SpawnPlacementType;Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/entity/SpawnPlacements$SpawnPredicate;)V',
           'accessible field net/minecraft/world/item/crafting/ShapedRecipe pattern Lnet/minecraft/world/item/crafting/ShapedRecipePattern;',
           'accessible field net/minecraft/world/item/crafting/Ingredient values Lnet/minecraft/core/HolderSet;']
path = pathlib.Path('src/port/resources/mekanism.classtweaker')
path.parent.mkdir(parents=True, exist_ok=True)
path.write_bytes(('\n'.join(output) + '\n').encode())
print(len(entries), path)
