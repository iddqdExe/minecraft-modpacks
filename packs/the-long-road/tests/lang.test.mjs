import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { chapters } from './book-data.mjs';

const core = fileURLToPath(new URL('../../../mods/sbs-core/', import.meta.url));
const resources = join(core, 'src/main/resources');
const assets = join(resources, 'assets');
const lang = (ns, locale) => join(assets, ns, 'lang', locale + '.json');
const json = path => JSON.parse(readFileSync(path, 'utf8'));
const mods = process.env.TLR_MODS;
const original = process.env.TLR_AETHER_SOURCE;

// По умолчанию id Fabric совпадает с пространством имён.
const smithing = {
  jar: 'Smithing-Progression-', nested: 'META-INF/jars/smithing-progression-26.3.jar', id: 'smithing_progression',
};
const create = { jar: 'create-fly-', id: 'create' };
const sources = {
  sbs_core: {},
  sbs_core_enderite: {},
  sbs_core_navigation: {},
  corerpg_quests: { jar: 'corerpg_quests-fabric-', allow: ['X', 'Y', 'Z'] },
  smithing_progression: { ...smithing, allow: ['Smithing Progression'] },
  unbreakable_smithing: smithing,
  primity: { jar: 'primity-', allow: ['Primity'] }, // Название мода и его вкладки.
  ignity: { jar: 'ignity-' },
  dnt: { jar: 'dungeons-and-taverns-', id: 'mr_dungeons_andtaverns' },
  assortedchests: { jar: 'assortedchests-fabric-' },
  assortedlevelupgrades: { jar: 'assortedlevelupgrades-fabric-' },
  assortedlib: { jar: 'assortedlib-fabric-' },
  jade: {
    jar: 'Jade-',
    // Названия мода и тем, оси координат и служебные данные языка.
    allow: ['Jade', 'One Probe', 'Create', 'X {0} Y {1} Z {2} ', '{lang:[ru_ru],nameClasses:{}}'],
  },
  jei: {
    jar: 'jei-',
    // Обозначения клавиш и сочетаний на разных платформах.
    allow: ['SHIFT', 'CTRL', 'CMD', 'ALT', 'Command', 'Cmd', 'SHIFT + %s', 'CTRL + %s', 'CMD + %s', 'ALT + %s'],
  },
  create: { ...create, allow: ['Create', 'Ctrl', 'Shift', 'killtps', '> %1$s x%2$s', ' >| %1$s'] },
  flywheel: create,
  ponder: { ...create, allow: ['Ponder', 'Ctrl +'] },
  stellarity: {
    jar: 'Stellarity-',
    // Авторы картин, названия записи и сервисов, счётчики ингредиентов.
    allow: ['Stellarity', 'Modrinth', 'Discord', '4x', '8x', 'ZUN - Fires of Hokkai',
      'Cohara', 'Kohara', 'Bush', 'Opliz', 'Alligator', 'DocBrown2010641'],
  },
  punchy: {
    jar: 'punchy-',
    // Названия модов и сервиса, многоточие, оси и имена полей профиля в строке отладки.
    allow: ['Punchy!', 'Punchy', 'Punchy Moves', 'Discord', '💬 Discord 💬 ', '...', 'X', 'Y', 'Z',
      'offX', 'offY', 'offZ', 'rotX', 'rotY', 'rotZ', 'scale', 'pivotX', 'pivotY', 'pivotZ'],
  },
  entity_model_features: { jar: 'entity_model_features-' },
  entity_texture_features: {
    jar: 'entity_texture_features-',
    // Названия модов в списке плащей и предупреждениях уже есть в ru_ru самого ETF.
    allow: ['ETF', 'OptiFine', 'Enhanced Block Entities', 'Figura', 'Quark'],
  },
  mvs: { jar: 'MoogsVoyagerStructures-', allow: ["Moog's Voyager Structures", 'Ko-fi', 'CurseForge', 'Modrinth'] },
  endrem: { jar: 'endrem-fabric-', allow: ['End Remastered', /^§7§o§khttps:\/\/www\.youtube\.com\/watch\?v=[\w-]+$/] },
  enderitemod: { jar: 'enderitemod-fabric-' },
  polymorph_plus: { jar: 'polymorph_plus-fabric-' },
  'fabric-convention-tags-v2': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-convention-tags-v2-' },
  sodium: { jar: 'sodium-fabric-' },
  tectonic: { jar: 'tectonic-' },
  // В Tectonic и Lithostitched одна версия Apollib (1.2.4). Fabric Loader загружает одну копию.
  apollib: { jar: 'tectonic-', nested: 'META-INF/jars/apollib-' },
  reliable_remover: { jar: 'reliable_remover-', allow: ['Reliable Remover'] }, // Название мода в управлении.
  reliable_recipes: { jar: 'reliable_recipes-' },
  // Названия мода и социальной сети.
  lambdynlights: { jar: 'lambdynamiclights-', allow: ['LambDynamicLights', 'Bluesky'] },
  dynamic_fps: { jar: 'dynamic-fps-', nested: 'META-INF/jars/dynamic-fps-', id: 'dynamic_fps_common' },
  appleskin: { jar: 'appleskin-fabric-' },
  notenoughanimations: { jar: 'notenoughanimations-fabric-' },
  mezz_config: { jar: 'mezz_config-' },
  // Названия мода и библиотеки в заголовках окон.
  moogs_structures: { jar: 'MoogsStructureLib-', allow: ["Moog's Structures", "Moog's Structure Lib"] },
  entityculling: { jar: 'entityculling-fabric-', allow: ['EntityCulling'] }, // Название мода.
  // В Entity Culling и Not Enough Animations один и тот же TRender 1.0.18.
  // Fabric Loader загружает одну копию. Trender — название библиотеки в интерфейсе.
  trender: { jar: 'entityculling-fabric-', nested: 'META-INF/jars/TRender-', allow: ['Trender'] },
  modmenu: {
    jar: 'modmenu-',
    // Названия мода, игры, платформы и сервисов в списке ссылок.
    allow: ['Mod Menu', 'Minecraft', 'Java', 'Bluesky', 'Buy Me a Coffee', 'Coindrop', 'Crowdin', 'CurseForge',
      'Discord', 'Flattr', 'GitHub Sponsors', 'Ko-fi', 'Liberapay', 'Mastodon', 'Modrinth', 'Open Collective',
      'Patreon', 'PayPal', 'Reddit', 'Twitch', 'YouTube'],
  },
  // Словарь Placeholder API 3.2.0 в Mod Menu совпадает со словарём отдельного мода.
  placeholderapi: { jar: 'placeholder-api-', id: 'placeholder-api' },
  'fabric-mod-protocol-api-v1': {
    jar: 'fabric-api-', nested: 'META-INF/jars/fabric-mod-protocol-api-v1-',
    allow: ['Fabric API'], // Название обязательного мода.
  },
  'fabric-registry-sync-v0': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-registry-sync-v0-' },
  'fabric-data-attachment-api-v1': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-data-attachment-api-v1-' },
  terralith: { jar: 'Terralith_' },
  // Название мода и кнопки его меню, формат архива и графический API.
  aetherium: { jar: 'aetherium-', allow: ['Aetherium', 'Aetherium...', 'Zip', 'Vulkan'] },
  cristellib: { jar: 'cristellib-fabric-' },
  globalpacks: { jar: 'globalpacks-fabric-' },
  betteradvancements: { jar: 'BetterAdvancements-', allow: [' — '] }, // Разделитель частей заголовка.
  // В русском словаре мода совпадают с оригиналом только сочетания клавиш.
  'cloth-config2': {
    jar: 'cloth-config-fabric-', id: 'cloth-config', noOverrides: true,
    allow: ['Alt + %s', 'Ctrl + %s', 'Shift + %s'],
  },
  // В библиотеке нашего порта Powah сохранены единицы энергии, объёма и температуры.
  lollipop: {
    jar: 'powah-fabric-', id: 'powah', noOverrides: true,
    allow: ['%s FE', '%s FE/%s mb', '%s FE/t', '%s/%s FE', '%s mB', '%s mb/t', '%s/%s mB', '%s C'],
  },

  // Порт читает оригинальные ресурсы Aether II, в том числе вложенный Nitrogen.
  aether_ii: { jar: 'aether_ii-fabric-', original: true, allow: ['The Aether II', 'Aether II', 'Aether', '???', '%sx%s'] },
  nitrogen_internals: { jar: 'nitrogen_internals-fabric-', original: true, nested: 'META-INF/jarjar/nitrogen_internals-' },
  cumulus_menus: { jar: 'cumulus_menus-fabric-', allow: ['Minecraft', 'Q', 'W'] },
  oritech: {
    jar: 'oritech-fabric-',
    allow: ['Oritech', 'NBT', 'K', 'M', 'B', '🥣: +%s', '🔌: %s', '%d/%d RF', '%d RF', '⌛ %s%% ', '⚡ %s%% ',
      '🛞 %s su/t', '🔋 %d RF '],
  },
  powah: { jar: 'powah-fabric-', allow: ['Powah'] },
  mekanism: {
    jar: 'mekanism-fabric-',
    // В настройках сохраняем название MekaSuit, как и в игровых строках.
    allow: ['Mekanism', 'MekaSuit', 'QIO', 'NeoForge', 'Ctrl+C, Ctrl+V', 'FE', 'ID: %1$s', 'RGB:', 'RGBA:',
      'STP', 'C', 'F', 'K', 'R', '%1$s mB', '%1$s/mB', '%1$s/t', '%1$s: %2$s mB', '%1$s x %2$s x %3$s',
      '%1$sx%1$s', '%1$s mB/t', '%1$s (%2$s mB)', '%1$s / %2$s mB', '- %1$s: x%2$s'],
  },
  mekanismgenerators: { jar: 'mekanism-generators-' },
  // Разделитель пути и кнопки добавления, перемещения и удаления элементов списка.
  forgeconfigapiport: { jar: 'ForgeConfigAPIPort-', allow: ['>', '+', '⏶', '⏷', '❌'] },
};

// Согласованные 15.12.2026 исправления готовых переводов. Указываем обе формы,
// чтобы при исправлении исходного мода обнаружить и убрать лишнее переопределение.
const corrections = {
  lambdynlights: {
    // Название режима служит и подписью перехода из узкого меню Sodium.
    'lambdynlights.option.mode': ['Динамическое освещение', 'Динамич. свет'],
  },
  entity_texture_features: {
    // В главном меню ETF длинные подписи уходят за края кнопок.
    'config.entity_features.per_entity_settings': ['Настройки для каждой сущности', 'Настройки сущностей'],
    'config.entity_features.undo': ['Отменить изменения', 'Отменить'],
  },
  oritech: {
    // «Сборка» — процесс. В достижении тот же блок назван ассемблером.
    'block.oritech.assembler': ['Сборка', 'Сборщик'],
    'advancements.oritech.assembler.description': [/ассемблер/i, /сборщик/i],
    // Машина рубит деревья. Название материала здесь вводит в заблуждение.
    'block.oritech.tree_cutter': ['Деревянный резак', 'Станок для рубки'],
    'item.oritech.jetpack': ['Реактивный Ранец', 'Реактивный ранец'], // лишняя заглавная
  },
  mekanism: {
    // Название блока и заголовок его окна должны совпадать с книгой.
    'block.mekanism.qio_dashboard': ['QIO Панель', 'Панель QIO'],
    'container.mekanism.qio_dashboard': ['QIO Панель', 'Панель QIO'],
    // пустая подпись в готовом переводе
    'configuration.mekanism.general.misc.upgrade_multiplier': ['', 'Макс. множитель улучшений'],
    // Ванильная твёрдость брони. Две точки в ключах есть в оригинале.
    'configuration.mekanism..gear.meka_suit.toughness': ['Стойкость', 'Твёрдость брони'],
    'configuration.mekanism..gear.meka_suit.toughness.tooltip': ['Значение стойкости MekaSuit.', 'Твёрдость брони MekaSuit.'],
    // В строке оставляем название блока, в подсказке уточняем, что вмещает блок.
    'configuration.mekanism.capacity.laser_amplifier.energy': ['Вместимость энергии лазерного усилителя', 'Усилитель лазера'],
    'configuration.mekanism.capacity.laser_amplifier.energy.tooltip': [
      'Базовая вместимость энергии лазерного усилителя',
      'Базовая энергоёмкость усилителя лазера.',
    ],
    'configuration.mekanism.capacity.laser_tractor_beam.energy': ['Вместимость энергии лазерного тягового луча', 'Лазерный преломитель'],
    'configuration.mekanism.capacity.sps_port.energy': ['Вместимость энергии порта SPS', 'Порт SPS'],
    'configuration.mekanism.capacity.sps_port.energy.tooltip': [
      'Базовая вместимость порта SPS. Также определяет максимальную выходную скорость.',
      'Базовая энергоёмкость порта SPS. Она же задаёт максимальную скорость выдачи энергии.',
    ],
    'configuration.mekanism.capacity.teleporter.energy': ['Вместимость энергии телепорта', 'Телепорт'],
    // Доступность, интерфейс и QIO. Полные подписи с многоточием должны помещаться в поле.
    'configuration.mekanism.client.accessibility': ['Настройки специальных возможностей', 'Специальные возможности'],
    'configuration.mekanism.client.accessibility.button': ['Изменить настройки специальных возможностей', 'Настроить доступность'],
    'configuration.mekanism.client.accessibility.mode_change.scroll': ['Изменение режима прокрутки', 'Смена режима прокруткой'],
    'configuration.mekanism.client.accessibility.tooltip': [
      'Настройки доступности Mekanism. Здесь можно найти параметры, такие как масштаб интерфейса.',
      'Настройки специальных возможностей Mekanism. Некоторые параметры, например масштаб интерфейса, находятся в других разделах клиентских настроек.',
    ],
    'configuration.mekanism.client.accessibility.white_radial_text.tooltip': [
      'Пытается принудительно отображать весь текст в радиальных меню белым цветом вместо цвета, соответствующего режиму выбранного сектора.',
      'По возможности показывать все надписи радиального меню белым цветом вместо цвета соответствующего режима.',
    ],
    'configuration.mekanism.client.hud': ['Настройки Интерфейса', 'Настройки интерфейса'],
    'configuration.mekanism.client.hud.avoid_subtitles': ['Избегать Наложения Субтитров', 'Не перекрывать субтитры'],
    'configuration.mekanism.client.hud.button': ['Изменить Настройки Интерфейса', 'Настроить интерфейс'],
    'configuration.mekanism.client.hud.compass.tooltip': ['Показывать компас, когда одет шлем MekaSuit.', 'Показывать компас, когда надет шлем MekaSuit.'],
    'configuration.mekanism.client.hud.jitter.tooltip': [
      'Визуальная тряска интерфейса МекаКостюма, видна, когда игрок двигает головой. Большие значения увеличивают силу тряски.',
      'Насколько сильно дрожит интерфейс MekaSuit при поворотах головы. Чем больше значение, тем сильнее дрожание.',
    ],
    'configuration.mekanism.client.hud.mekasuit.energy_bar': ['Полоса энергии Mekasuit', 'Полоса энергии MekaSuit'],
    'configuration.mekanism.client.hud.reverse.tooltip': [
      'Перемещает компас на правую сторону экрана, а список модулей MekaSuit на левую. Внимание: это может вызвать наложение субтитров с частями интерфейса, такими как компас.',
      'Выровнять текст интерфейса по правому краю, перенести компас вправо, а список модулей MekaSuit — влево. Субтитры могут перекрыть часть интерфейса, например компас.',
    ],
    'configuration.mekanism.client.qio.button': ['Изменить Настройки QIO', 'Настроить QIO'],
    // Для окон называем само окно и используем одну кнопку «Изменить положение».
    'configuration.mekanism.client.last_window_positions': ['Последняя позиция окна', 'Положения окон'],
    'configuration.mekanism.client.last_window_positions.button': ['Изменить позицию окна', 'Изменить положение'],
    'configuration.mekanism.client.last_window_positions.color': ['Цвет позиции окна', 'Выбор цвета'],
    'configuration.mekanism.client.last_window_positions.color.button': ['Изменить позицию цвета', 'Изменить положение'],
    'configuration.mekanism.client.last_window_positions.crafting0': ['Позиция окна создания 1', 'Окно крафта 1'],
    'configuration.mekanism.client.last_window_positions.crafting0.button': ['Изменить позицию создания', 'Изменить положение'],
    'configuration.mekanism.client.last_window_positions.crafting1': ['Позиция окна создания 2', 'Окно крафта 2'],
    'configuration.mekanism.client.last_window_positions.crafting1.button': ['Изменить позицию создания', 'Изменить положение'],
    'configuration.mekanism.client.last_window_positions.crafting2': ['Позиция окна создания 3', 'Окно крафта 3'],
    'configuration.mekanism.client.last_window_positions.crafting2.button': ['Изменить позицию создания', 'Изменить положение'],
    'configuration.mekanism.client.last_window_positions.mekasuit_helmet': ['Позиция окна шлема МекаКостюма', 'Шлем MekaSuit'],
    'configuration.mekanism.client.last_window_positions.mekasuit_helmet.button': ['Изменить позицию шлема МекаКостюма', 'Изменить положение'],
    // Зарядка задаётся в процентах от полного заряда за такт, а не в FE.
    'configuration.mekanism.gear.bow.charge_rate.tooltip': [
      'Количество энергии которое электрический лук может принять за тик.',
      'Какой процент от полного заряда электрический лук может принять за такт.',
    ],
    'configuration.mekanism.gear.disassembler.charge_rate.tooltip': [
      'Количество энергии которое может принять атомный разборщик за тик.',
      'Какой процент от полного заряда атомный разборщик может принять за такт.',
    ],
    'configuration.mekanism.gear.energy_table.charge_rate.tooltip': [
      'Количество энергии которое энергетический планшет может принять за тик.',
      'Какой процент от полного заряда энергетический планшет может принять за такт.',
    ],
    'configuration.mekanism.gear.free_runners.charge_rate.tooltip': [
      'Количество энергии которое бегунки могут принять за тик.',
      'Какой процент от полного заряда бегунки могут принять за такт.',
    ],
    'configuration.mekanism.gear.meka_tool.charge_rate.tooltip': [
      'Количество энергии которое Meka-Инструмент может принять за тик. Квадратично увеличивается за счёт улучшений.',
      'Какой процент от полного заряда Meka-Инструмент может принять за такт.',
    ],
    'configuration.mekanism.gear.portable_teleporter.charge_rate.tooltip': [
      'Количество энергии которое Переносной телепорт может принять за тик.',
      'Какой процент от полного заряда переносной телепорт может принять за такт.',
    ],
    // Снаряжение. Исправлены регистр, согласование и описание расхода энергии.
    'configuration.mekanism.gear.bow.energy_usage.flame.tooltip': [
      'Энергии потребляется электрическим луком когда огненный режим активирован.',
      'Расход энергии на выстрел из электрического лука в огненном режиме.',
    ],
    'configuration.mekanism.gear.bow.energy_usage.tooltip': [
      'Энергии потребляется при использовании электрического лука.',
      'Расход энергии на выстрел из электрического лука.',
    ],
    'configuration.mekanism.gear.disassembler.attack_speed': ['Скорость Атаки', 'Скорость атаки'],
    'configuration.mekanism.gear.disassembler.energy_usage': ['Использование энергии', 'Расход энергии'],
    'configuration.mekanism.gear.disassembler.energy_usage.tooltip': [
      'Базовое энергопотребление атомным разборщиком (Умножается на коэффициент скорости)',
      'Базовый расход энергии атомного разборщика при добыче.',
    ],
    'configuration.mekanism.gear.disassembler.energy_usage.weapon.tooltip': [
      'Количество энергии затрачиваемое атомным разборщиком в качестве оружия.',
      'Расход энергии на удар атомным разборщиком.',
    ],
    'configuration.mekanism.gear.disassembler.max_energy.tooltip': [
      'Максимальное количество энергии вмещаемое атомный разборщик.',
      'Сколько энергии вмещает атомный разборщик.',
    ],
    'configuration.mekanism.gear.energy_table.max_energy.tooltip': [
      'Максимальное количество энергии вмещаемое энергетическим планшетом.',
      'Сколько энергии вмещает энергетический планшет.',
    ],
    'configuration.mekanism.gear.free_runners': ['Бегунок', 'Бегунки'],
    'configuration.mekanism.gear.free_runners.fall.energy.tooltip': [
      'Множитель потребления энергии для уменьшения урона от падения с ботинками MekaSuit. Формула потребления энергии: Урон от падения * высота. (1 урон от падения это 1 половинка сердца)',
      'Расход энергии бегунков на единицу поглощённого урона от падения. Единица урона равна половине сердца.',
    ],
    'configuration.mekanism.gear.free_runners.max_energy.tooltip': [
      'Максимальное количество энергии вмещаемое бегунками.',
      'Сколько энергии вмещают бегунки.',
    ],
    'configuration.mekanism.gear.portable_teleporter.max_energy.tooltip': [
      'Максимальное количество энергии вмещаемое Переносным телепортом.',
      'Сколько энергии вмещает переносной телепорт.',
    ],
    // Расход MekaSuit. Уточнены единицы, условия расхода и названия модулей.
    'configuration.mekanism.gear.meka_suit.charge_rate.inventory.tooltip': [
      'Скорость зарядки предметов в инвентаре в FE/t когда установлен модуль распределения энергии.',
      'Скорость зарядки предметов в инвентаре игрока модулем «Распределение энергии» в FE/t.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.elytra.tooltip': [
      'Энергии затрачивает MekaSuit каждую секунду с модулем элитр.',
      'Расход энергии MekaSuit за секунду полёта с модулем «Элитра».',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.fall.tooltip': [
      'Множитель потребления энергии для уменьшения урона от падения с ботинками MekaSuit. Формула потребления энергии: Урон от падения * высота. (1 урон от падения это 1 половинка сердца)',
      'Расход энергии ботинок MekaSuit на единицу поглощённого урона от падения. Единица урона равна половине сердца.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.flight.tooltip': [
      'Энергии затрачивает MekaSuit в тик с модулем гравитационная модуляция.',
      'Базовый расход энергии MekaSuit за такт полёта с модулем «Гравитационная модуляция».',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.food.tooltip': [
      'Энергии затрачивает MekaSuit за половину окорока при инъекции питания.',
      'Расход энергии модуля «Питание» на восстановление одной единицы сытости (половины значка на шкале голода).',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.jump.tooltip': [
      'Энергии затрачивает MekaSuit при добавлении 0,1 к прыжку.',
      'Расход энергии MekaSuit на каждые 0,1 прибавки к вертикальной скорости при прыжке.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.magic.tooltip': [
      'Множитель затрата энергии для предотвращения магического урона с модулем дыхательной защиты. Формула потребления энергии: Магический урон * защиту от магии. (1 магический урон это 1 половинка сердца).',
      'Расход энергии модуля «Дыхательная защита» на единицу поглощённого магического урона. Единица урона равна половине сердца.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.magnet.tooltip': [
      'Энергии затрачивает MekaSuit в тик при притягивании одного предмета.',
      'Базовый расход энергии MekaSuit за такт притяжения одного предмета. Расход умножается на выбранную дальность модуля «Магнит».',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.potion.tooltip': [
      'Энергии затрачивает MekaSuit при снижении эффекта зелья.',
      'Сколько энергии MekaSuit расходует за такт, чтобы сократить время действия одного эффекта зелья.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.sprint.tooltip': [
      'Энергии затрачивает MekaSuit при добавлении 0,1 к скорости спринта.',
      'Расход энергии MekaSuit на каждые 0,1 прибавки к скорости бега.',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.swim.tooltip': [
      'Энергии затрачивает MekaSuit в тик при использовании гидростатического отталкивателя.',
      'Расход энергии MekaSuit за такт работы модуля «Гидростатический отталкиватель».',
    ],
    'configuration.mekanism.gear.meka_suit.energy_usage.vision.tooltip': [
      'Энергии затрачивает MekaSuit в тик при использовании ночного зрения.',
      'Расход энергии MekaSuit за такт работы модуля «Ночное зрение».',
    ],
    // Meka-Инструмент. Название из игры, стоимость действий и единицы расстояния и урона.
    'configuration.mekanism.gear.meka_tool.axe.tooltip': [
      'Энергии затрачивает Meka-Инструмент в качестве топора при обтёсывании брёвен, соскабливания или удаления воска.',
      'Расход энергии Meka-Инструмента в режиме топора при обтёсывании брёвен, очистке меди от окислов или снятии воска.',
    ],
    'configuration.mekanism.gear.meka_tool.capacity.tooltip': [
      'Энергоемкость Meka-Инструмента без установленных обновлений. Квадратично увеличивается за счёт улучшений.',
      'Энергоёмкость Meka-Инструмента без улучшений. С улучшениями она растёт квадратично.',
    ],
    'configuration.mekanism.gear.meka_tool.energy_usage.silk.tooltip': [
      'Энергопотребление Meka-Tool с шёлковым касанием. (Умножается от коэффициента скорости)',
      'Дополнительный расход энергии Meka-Инструмента при добыче с «Шёлковым касанием».',
    ],
    'configuration.mekanism.gear.meka_tool.energy_usage.teleport.tooltip': [
      'Затраты энергии для телепортации на 10 блоков с помощью Meka-Инструмента.',
      'Расход энергии Meka-Инструмента на телепортацию на один блок.',
    ],
    'configuration.mekanism.gear.meka_tool.energy_usage.weapon.tooltip': [
      'Затраты энергии для нанесения 4 единицы урона с помощью Meka-Инструмента.',
      'Расход энергии Meka-Инструмента на нанесение 4 единиц урона.',
    ],
    'configuration.mekanism.gear.meka_tool.hoe.tooltip': [
      'Затраты энергии при использовании Meka-Инструмента как мотыга.',
      'Расход энергии Meka-Инструмента при использовании в качестве мотыги.',
    ],
    'configuration.mekanism.gear.meka_tool.shear.entity.tooltip': [
      'Затраты энергии при использовании Meka-Инструмента для стрижки существ.',
      'Расход энергии Meka-Инструмента на стрижку сущностей.',
    ],
    'configuration.mekanism.gear.meka_tool.shovel.tooltip': [
      'Затраты энергии при использовании Meka-Инструмента как лопата для создания тропинок и тушения костров.',
      'Расход энергии Meka-Инструмента в режиме лопаты при создании тропинок и тушении костров.',
    ],
    // Резервуар, нагреватель, тяжёлая вода и полоний. Регистр и единицы измерения.
    'configuration.mekanism.general.dynamic_tank.capacity': ['Вместимость за блок', 'Вместимость на блок'],
    'configuration.mekanism.general.dynamic_tank.capacity.tooltip': [
      'Количество mB, которое добавляет каждый блок динамического резервуара к общему объему. Общая вместимость = объем * mb на блок резервуара',
      'Сколько mB добавляет каждый блок динамического резервуара. Общая вместимость равна объёму в блоках, умноженному на mBPerTank.',
    ],
    'configuration.mekanism.general.heater.resistive.efficiency.tooltip': [
      'Количество тепловой энергии, создаваемой из одной единицы FE в Устойчивом нагревателе.',
      'Сколько тепла вырабатывает устойчивый нагреватель из 1 FE.',
    ],
    'configuration.mekanism.general.pump.heavy_water': ['Количество Тяжелой Воды', 'Количество тяжёлой воды'],
    'configuration.mekanism.general.sps.antimatter_cost': ['Полония На Антиматерию', 'Полония на антиматерию'],
    'configuration.mekanism.general.sps.antimatter_cost.tooltip': [
      'Сколько полония в mB нужно обработать, чтобы получить 1 mB антиматерии. Входная ёмкость бака в 2 раза больше этого значения.',
      'Сколько mB полония нужно для получения 1 mB антиматерии. Вместимость входного бака вдвое больше этого значения.',
    ],
    // Квантовый телепорт. Буфер одной частоты ограничивает передачу за такт.
    'configuration.mekanism.general.qe.buffer.chemical.tooltip': [
      'Максимальный буфер химикатов (в mB) для частоты Квантового телепортера — то есть максимальная скорость передачи за тик на одну частоту. По умолчанию равна вместимости совершенного химического бака.',
      'Размер буфера химикатов в mB на одной частоте квантового телепорта. Определяет предел передачи за такт. По умолчанию равен вместимости совершенного химического бака.',
    ],
    'configuration.mekanism.general.qe.buffer.energy.tooltip': [
      'Максимальный буфер энергии (в FE) для частоты Квантового телепортера — то есть максимальная скорость передачи за тик на одну частоту. По умолчанию равна вместимости совершенного энергетического куба.',
      'Размер буфера энергии в FE на одной частоте квантового телепорта. Определяет предел передачи за такт. По умолчанию равен энергоёмкости совершенного энергетического куба.',
    ],
    'configuration.mekanism.general.qe.buffer.fluid.tooltip': [
      'Максимальный буфер жидкостей (в mB) для частоты Квантового телепортера — то есть максимальная скорость передачи за тик на одну частоту. По умолчанию равна вместимости совершенного жидкостного бака.',
      'Размер буфера жидкостей в mB на одной частоте квантового телепорта. Определяет предел передачи за такт. По умолчанию равен вместимости совершенного жидкостного бака.',
    ],
    // В настройке сторон различаем автоматическое и ручное извлечение.
    'configuration.mekanism.config_type': ['%1$s настройка', 'Настройки (%1$s)'],
    'configuration.mekanism.no_eject': ['Невозможно извлечь', 'Нет автоизвлечения'],
    'configuration.mekanism.no_eject.tooltip': [
      'Авто-выброс не поддерживается, ручное извлечение всё ещё возможно.',
      'Автоизвлечение не поддерживается. Ручное извлечение при этом может быть доступно.',
    ],
    'configuration.mekanism.side.clear': ['Очистить настройки всех сторон ', 'Сбросить все стороны'],
    'configuration.mekanism.side.clear.all': [
      'Удерживайте Shift, чтобы очистить стороны всех типов вещества сразу',
      'Удерживайте Shift, чтобы сбросить настройки сторон сразу для всех типов передачи.',
    ],
    'configuration.mekanism.side.increment': [
      'Наращивание боковой конфигурации (меняет все стороны на следующий или предыдущий тип конфигурации)',
      'Переключить все стороны на следующий или предыдущий режим',
    ],
    // Уровни внутри фразы пишутся со строчной. В игре Creative — «творческий», Universal Cable — «универсальный провод».
    'configuration.mekanism.tier.chemical_tank.advanced.rate.tooltip': [
      'Выходная скорость в mB у Продвинутого химического бака.',
      'Скорость выдачи продвинутого химического бака (mB/t).',
    ],
    'configuration.mekanism.tier.chemical_tank.advanced.storage.tooltip': [
      'Вместимость Продвинутого химического бака в mB.',
      'Вместимость продвинутого химического бака в mB.',
    ],
    'configuration.mekanism.tier.chemical_tank.basic.rate.tooltip': [
      'Выходная скорость в mB у Базового химического бака.',
      'Скорость выдачи базового химического бака (mB/t).',
    ],
    'configuration.mekanism.tier.chemical_tank.basic.storage.tooltip': [
      'Вместимость Базового химического бака в mB.',
      'Вместимость базового химического бака в mB.',
    ],
    'configuration.mekanism.tier.chemical_tank.creative.rate.tooltip': [
      'Выходная скорость в mB у Творческого химического бака.',
      'Скорость выдачи творческого химического бака (mB/t).',
    ],
    'configuration.mekanism.tier.chemical_tank.creative.storage.tooltip': [
      'Вместимость Творческого химического бака в mB.',
      'Вместимость творческого химического бака в mB.',
    ],
    'configuration.mekanism.tier.chemical_tank.elite.rate.tooltip': [
      'Выходная скорость в mB у Элитного химического бака.',
      'Скорость выдачи элитного химического бака (mB/t).',
    ],
    'configuration.mekanism.tier.chemical_tank.elite.storage.tooltip': [
      'Вместимость Элитного химического бака в mB.',
      'Вместимость элитного химического бака в mB.',
    ],
    'configuration.mekanism.tier.chemical_tank.ultimate.rate.tooltip': [
      'Выходная скорость в mB у Совершенного химического бака.',
      'Скорость выдачи совершенного химического бака (mB/t).',
    ],
    'configuration.mekanism.tier.chemical_tank.ultimate.storage.tooltip': [
      'Вместимость Совершенного химического бака в mB.',
      'Вместимость совершенного химического бака в mB.',
    ],
    'configuration.mekanism.tier.energy_cube.advanced.rate.tooltip': [
      'Выходная скорость у Продвинутого энергетического куба.',
      'Скорость выдачи продвинутого энергетического куба (FE/t).',
    ],
    'configuration.mekanism.tier.energy_cube.advanced.storage.tooltip': [
      'Вместимость Продвинутого энергетического куба.',
      'Вместимость продвинутого энергетического куба.',
    ],
    'configuration.mekanism.tier.energy_cube.basic.rate.tooltip': [
      'Выходная скорость у Базового энергетического куба.',
      'Скорость выдачи базового энергетического куба (FE/t).',
    ],
    'configuration.mekanism.tier.energy_cube.basic.storage.tooltip': [
      'Вместимость Базового энергетического куба.',
      'Вместимость базового энергетического куба.',
    ],
    'configuration.mekanism.tier.energy_cube.creative.rate.tooltip': [
      'Выходная скорость у Творческого энергетического куба.',
      'Скорость выдачи творческого энергетического куба (FE/t).',
    ],
    'configuration.mekanism.tier.energy_cube.creative.storage.tooltip': [
      'Вместимость Творческого энергетического куба.',
      'Вместимость творческого энергетического куба.',
    ],
    'configuration.mekanism.tier.energy_cube.elite.rate.tooltip': [
      'Выходная скорость у Элитного энергетического куба.',
      'Скорость выдачи элитного энергетического куба (FE/t).',
    ],
    'configuration.mekanism.tier.energy_cube.elite.storage.tooltip': [
      'Вместимость Элитного энергетического куба.',
      'Вместимость элитного энергетического куба.',
    ],
    'configuration.mekanism.tier.energy_cube.ultimate.rate.tooltip': [
      'Выходная скорость у Совершенного энергетического куба.',
      'Скорость выдачи совершенного энергетического куба (FE/t).',
    ],
    'configuration.mekanism.tier.energy_cube.ultimate.storage.tooltip': [
      'Вместимость Совершенного энергетического куба.',
      'Вместимость совершенного энергетического куба.',
    ],
    'configuration.mekanism.tier.fluid_tank.advanced.rate.tooltip': [
      'Выходная скорость в mB у Продвинутого жидкостного бака.',
      'Скорость выдачи продвинутого жидкостного бака (mB/t).',
    ],
    'configuration.mekanism.tier.fluid_tank.advanced.storage.tooltip': [
      'Вместимость Продвинутого жидкостного бака в mB.',
      'Вместимость продвинутого жидкостного бака в mB.',
    ],
    'configuration.mekanism.tier.fluid_tank.basic.rate.tooltip': [
      'Выходная скорость в mB у Базового жидкостного бака.',
      'Скорость выдачи базового жидкостного бака (mB/t).',
    ],
    'configuration.mekanism.tier.fluid_tank.basic.storage.tooltip': [
      'Вместимость Базового жидкостного бака в mB.',
      'Вместимость базового жидкостного бака в mB.',
    ],
    'configuration.mekanism.tier.fluid_tank.creative.rate.tooltip': [
      'Выходная скорость в mB у Творческого жидкостного бака.',
      'Скорость выдачи творческого жидкостного бака (mB/t).',
    ],
    'configuration.mekanism.tier.fluid_tank.creative.storage.tooltip': [
      'Вместимость Креативного жидкостного бака в mB.',
      'Вместимость творческого жидкостного бака в mB.',
    ],
    'configuration.mekanism.tier.fluid_tank.elite.rate.tooltip': [
      'Выходная скорость в mB у Элитного жидкостного бака.',
      'Скорость выдачи элитного жидкостного бака (mB/t).',
    ],
    'configuration.mekanism.tier.fluid_tank.elite.storage.tooltip': [
      'Вместимость Элитного жидкостного бака в mB.',
      'Вместимость элитного жидкостного бака в mB.',
    ],
    'configuration.mekanism.tier.fluid_tank.ultimate.rate.tooltip': [
      'Выходная скорость в mB у Совершенного жидкостного бака.',
      'Скорость выдачи совершенного жидкостного бака (mB/t).',
    ],
    'configuration.mekanism.tier.fluid_tank.ultimate.storage.tooltip': [
      'Вместимость Совершенного жидкостного бака в mB.',
      'Вместимость совершенного жидкостного бака в mB.',
    ],
    'configuration.mekanism.tier.induction.cell.advanced.storage.tooltip': [
      'Максимальное количество энергии которое может вместить Продвинутая индукционная ячейка.',
      'Максимальный запас энергии продвинутой индукционной ячейки.',
    ],
    'configuration.mekanism.tier.induction.cell.basic.storage.tooltip': [
      'Максимальное количество энергии которое может вместить Базовая индукционная ячейка.',
      'Максимальный запас энергии базовой индукционной ячейки.',
    ],
    'configuration.mekanism.tier.induction.cell.elite.storage.tooltip': [
      'Максимальное количество энергии которое может вместить Элитная индукционная ячейка.',
      'Максимальный запас энергии элитной индукционной ячейки.',
    ],
    'configuration.mekanism.tier.induction.cell.ultimate.storage.tooltip': [
      'Максимальное количество энергии которое может вместить Совершенная индукционная ячейка.',
      'Максимальный запас энергии совершенной индукционной ячейки.',
    ],
    'configuration.mekanism.tier.induction.provider.advanced.rate.tooltip': [
      'Максимальное количество энергии которое может принять или отдать Продвинутый индукционный поставщик.',
      'Сколько энергии может принять или отдать продвинутый индукционный поставщик.',
    ],
    'configuration.mekanism.tier.induction.provider.basic.rate.tooltip': [
      'Максимальное количество энергии которое может принять или отдать Базовый индукционный поставщик.',
      'Сколько энергии может принять или отдать базовый индукционный поставщик.',
    ],
    'configuration.mekanism.tier.induction.provider.elite.rate.tooltip': [
      'Максимальное количество энергии которое может принять или отдать Элитный индукционный поставщик.',
      'Сколько энергии может принять или отдать элитный индукционный поставщик.',
    ],
    'configuration.mekanism.tier.induction.provider.ultimate.rate.tooltip': [
      'Максимальное количество энергии которое может принять или отдать Совершенный индукционный поставщик.',
      'Сколько энергии может принять или отдать совершенный индукционный поставщик.',
    ],
    'configuration.mekanism.tier.transmitter.energy.advanced.storage.tooltip': [
      'Вместимость Продвинутого универсального кабеля в FE.',
      'Вместимость продвинутого универсального провода в FE.',
    ],
    'configuration.mekanism.tier.transmitter.energy.basic.storage.tooltip': [
      'Вместимость Базового универсального кабеля в FE.',
      'Вместимость базового универсального провода в FE.',
    ],
    'configuration.mekanism.tier.transmitter.energy.elite.storage.tooltip': [
      'Вместимость Элитного универсального кабеля в FE.',
      'Вместимость элитного универсального провода в FE.',
    ],
    'configuration.mekanism.tier.transmitter.energy.ultimate.storage.tooltip': [
      'Вместимость Совершенного универсального кабеля в FE.',
      'Вместимость совершенного универсального провода в FE.',
    ],
    // MachineEnergyContainer берёт из этих полей базовый расход за такт работы. Названия машин согласованы с игрой.
    'configuration.mekanism.usage.chemical_crystallizer.energy.tooltip': [
      'Энергии для одной операции в: Химический кристаллизатор',
      'Базовый расход энергии химического кристаллизатора за такт работы.',
    ],
    'configuration.mekanism.usage.chemical_dissolution_chamber.energy.tooltip': [
      'Энергии для одной операции в: Химическая камера растворения',
      'Базовый расход энергии химической камеры растворения за такт работы.',
    ],
    'configuration.mekanism.usage.chemical_infuser.energy.tooltip': [
      'Энергии для одной операции в: Химический наполнитель',
      'Базовый расход энергии химического наполнителя за такт работы.',
    ],
    'configuration.mekanism.usage.chemical_injection_chamber.energy.tooltip': [
      'Энергии для одной операции в: Химическая инъекционная камера',
      'Базовый расход энергии химической инъекционной камеры за такт работы.',
    ],
    'configuration.mekanism.usage.chemical_oxidizer.energy.tooltip': [
      'Энергии для одной операции в: Химический окислитель',
      'Базовый расход энергии химического окислителя за такт работы.',
    ],
    'configuration.mekanism.usage.chemical_washer.energy.tooltip': [
      'Энергии для одной операции в: Химический мойщик',
      'Базовый расход энергии химического мойщика за такт работы.',
    ],
    'configuration.mekanism.usage.combiner.energy.tooltip': [
      'Энергии для одной операции в: Объединитель',
      'Базовый расход энергии объединителя за такт работы.',
    ],
    'configuration.mekanism.usage.crusher.energy.tooltip': ['Энергии для одной операции в: Дробитель', 'Базовый расход энергии дробителя за такт работы.'],
    'configuration.mekanism.usage.digital_miner.energy.tooltip': [
      'Энергии для одной операции в: Цифровой шахтер',
      'Базовый расход энергии цифрового шахтёра за такт работы.',
    ],
    'configuration.mekanism.usage.electric_pump.energy.tooltip': [
      'Энергии для одной операции в: Электрическая помпа',
      'Базовый расход энергии электрической помпы за такт работы.',
    ],
    'configuration.mekanism.usage.energized_smelter.energy.tooltip': [
      'Энергии для одной операции в: Энергетическая плавильня',
      'Базовый расход энергии энергетической плавильни за такт работы.',
    ],
    'configuration.mekanism.usage.enrichment_chamber.energy.tooltip': [
      'Энергии для одной операции в: Камера обогащения',
      'Базовый расход энергии камеры обогащения за такт работы.',
    ],
    'configuration.mekanism.usage.fluidic_plenisher.energy.tooltip': [
      'Энергии для одной операции в: Жидкостный снабжатель',
      'Базовый расход энергии жидкостного заполнителя за такт работы.',
    ],
    'configuration.mekanism.usage.formulaic_assemblicator.energy.tooltip': [
      'Энергии для одной операции в: Формульный сборщик',
      'Базовый расход энергии формульного сборщика за такт работы.',
    ],
    'configuration.mekanism.usage.isotopic_centrifuge.energy.tooltip': [
      'Энергии для одной операции в: Изотопная центрифуга',
      'Базовый расход энергии изотопной центрифуги за такт работы.',
    ],
    'configuration.mekanism.usage.laser.energy.tooltip': ['Энергии для одной операции в: Лазер', 'Базовый расход энергии лазера за такт работы.'],
    'configuration.mekanism.usage.metallurgic_infuser.energy.tooltip': [
      'Энергии для одной операции в: Металлургический наполнитель',
      'Базовый расход энергии металлургического наполнителя за такт работы.',
    ],
    'configuration.mekanism.usage.modification_station.energy.tooltip': [
      'Энергии для одной операции в: Модификационная станция',
      'Базовый расход энергии модификационной станции за такт работы.',
    ],
    'configuration.mekanism.usage.nucleosynthesizer.energy.tooltip': [
      'Энергии для одной операции в: Антипротонный нуклеосинтезатор',
      'Базовый расход энергии антипротонного нуклеосинтезатора за такт работы.',
    ],
    'configuration.mekanism.usage.nutritional_liquifier.energy.tooltip': [
      'Энергии для одной операции в: Блендер',
      'Базовый расход энергии блендера за такт работы.',
    ],
    'configuration.mekanism.usage.osmium_compressor.energy.tooltip': [
      'Энергии для одной операции в: Осмиевый компрессор',
      'Базовый расход энергии осмиевого компрессора за такт работы.',
    ],
    'configuration.mekanism.usage.painting_machine.energy.tooltip': [
      'Энергии для одной операции в: Окрашиватель',
      'Базовый расход энергии окрашивателя за такт работы.',
    ],
    'configuration.mekanism.usage.pigment_extractor.energy.tooltip': [
      'Энергии для одной операции в: Экстрактор пигмента',
      'Базовый расход энергии экстрактора пигмента за такт работы.',
    ],
    'configuration.mekanism.usage.pigment_mixer.energy.tooltip': [
      'Энергии для одной операции в: Миксер пигментов',
      'Базовый расход энергии миксера пигментов за такт работы.',
    ],
    'configuration.mekanism.usage.precision_sawmill.energy.tooltip': [
      'Энергии для одной операции в: Лесопилка',
      'Базовый расход энергии лесопилки за такт работы.',
    ],
    'configuration.mekanism.usage.pressurized_reaction_chamber.energy.tooltip': [
      'Энергии для одной операции в: Герметичная реакционная камера',
      'Базовый расход энергии герметичной реакционной камеры за такт работы.',
    ],
    'configuration.mekanism.usage.purification_chamber.energy.tooltip': [
      'Энергии для одной операции в: Камера очистки',
      'Базовый расход энергии камеры очистки за такт работы.',
    ],
    'configuration.mekanism.usage.rotary_condensentrator.energy.tooltip': [
      'Энергии для одной операции в: Конденсатор вращения',
      'Базовый расход энергии ротационного конденсентратора за такт работы.',
    ],
    'configuration.mekanism.usage.seismic_vibrator.energy.tooltip': [
      'Энергии для одной операции в: Сейсмический вибромеханизм',
      'Базовый расход энергии сейсмического вибромеханизма за такт работы.',
    ],
    // Стабилизатор и телепорт. Расход за такт и за единицу расстояния.
    'configuration.mekanism.usage.stabilizer.energy.tooltip': ['Энергии за чанк в тик.', 'Расход энергии на один чанк за такт.'],
    'configuration.mekanism.usage.teleporter.base.tooltip': [
      'Базовое количество затрачиваемой энергии за телепортацию существа.',
      'Базовый расход энергии на телепортацию сущности.',
    ],
    'configuration.mekanism.usage.teleporter.distance.tooltip': [
      'FE за преодоленное расстояние во время телепортирования - sqrt(xDiff^2 + yDiff^2 + zDiff^2).',
      'Расход энергии в FE на единицу расстояния при телепортации. Расстояние вычисляется по формуле sqrt(xDiff^2 + yDiff^2 + zDiff^2).',
    ],
  },
  mekanismgenerators: {
    // Подписи настроек в стиле ядра. В заголовке generators.toml авторы указали модуль Tools.
    'mekanismgenerators.configuration.section.mekanism.generator.storage.toml.title': ['Mekanism: Generators - Конфигурация хранилища', 'Mekanism: Генераторы — настройки хранилищ'],
    'mekanismgenerators.configuration.section.mekanism.generators.gear.toml': ['Настройка снаряжения', 'Настройки снаряжения'],
    'mekanismgenerators.configuration.section.mekanism.generators.gear.toml.title': ['Mekanism: Генераторы - Конфигурация снаряжения', 'Mekanism: Генераторы — настройки снаряжения'],
    'mekanismgenerators.configuration.section.mekanism.generators.toml': ['Общая конфигурация', 'Общие настройки'],
    'mekanismgenerators.configuration.section.mekanism.generators.toml.title': ['Mekanism: Tools - Общая конфигурация', 'Mekanism: Генераторы — общие настройки'],
    'mekanismgenerators.configuration.title': ['Mekanism: Настройка генераторов', 'Настройки Mekanism: Генераторы'],
    // Подписи реакторов и число лопастей на одну катушку.
    'configuration.mekanismgenerators.server.fission.meltdowns.radius': ['Радиус Взрыва', 'Радиус взрыва'],
    'configuration.mekanismgenerators.server.fusion.capacity.fuel': ['Объём бака', 'Объём топливного бака'],
    'configuration.mekanismgenerators.server.turbine.blades': ['Лопасти турбины', 'Лопастей на катушку'],
    'configuration.mekanismgenerators.server.turbine.capacity.chemical': ['Химикатов на бак', 'Объём пара на блок'],
    // Выработка ветрогенератора ограничена высотой мира.
    'configuration.mekanismgenerators.server.generator.wind.gen.max.height.tooltip': [
      'Максимальное значение Y для генерации энергии ветрогенераторов. Это значение достигается по логической высоте мира. Например, для миров, таких как Незера, высота 256 блоков, но с потолком в 128 блоков, это было бы застряло 128.',
      'Максимальная высота Y, до которой растёт выработка ветрогенератора. Предел задаёт логическая высота мира. Например, в Незере при общей высоте 256 блоков она равна 128 блокам.',
    ],
    'configuration.mekanismgenerators.server.generator.wind.gen.min.height.tooltip': [
      'Минимальное значение Y для генерации ветрогенератора. Это значение достигается при минимальной высоте в мире.',
      'Минимальная высота Y, с которой растёт выработка ветрогенератора. Если указать значение ниже дна мира, отсчёт начнётся от дна.',
    ],
    // Короткие кнопки разделов. Скорость заполнения камеры измеряется в mB/t.
    'configuration.mekanismgenerators.server.hohlraum.button': ['Изменить реакционную камеру', 'Настроить камеру'],
    'configuration.mekanismgenerators.server.hohlraum.fill_rate': ['Частота заполнения', 'Скорость заполнения'],
    'configuration.mekanismgenerators.server.hohlraum.fill_rate.tooltip': [
      'Скорость в mB/t, на котором реакционная камера может принимать топливо D-T.',
      'Скорость заполнения реакционной камеры Д-Т топливом (mB/t).',
    ],
    'configuration.mekanismgenerators.server.turbine.button': ['Изменить настройки турбины', 'Настроить турбину'],
  },
};

function checkCorrections(ns, data, index) {
  for (const [key, variants] of Object.entries(corrections[ns] ?? {})) {
    const expected = variants[index];
    if (expected instanceof RegExp) assert.match(data[key], expected, key);
    else assert.equal(data[key], expected, key);
  }
}

function allowed(value, source) {
  // Числа и чистые шаблоны, например «%1$s: %2$s» или «%d / %d».
  const plain = value.replace(/%(?:\d+\$)?[sdf]|%%/g, '');
  return (/[\d%]/.test(value) && /^[\d\s.,:;!?+\-—/()[\]#%×<>≥≤]*$/.test(plain))
    || source.allow?.some(rule => typeof rule === 'string' ? rule === value : rule.test(value));
}

function translation(ns, source) {
  const raw = readFileSync(lang(ns, 'ru_ru'), 'utf8');
  const data = JSON.parse(raw);
  assert.ok(data && typeof data === 'object' && !Array.isArray(data) && Object.keys(data).length, ns);
  // Сканируем все строки целиком, чтобы двоеточие в тексте или экранированная кавычка
  // не стали ложным ключом. JSON.parse сам по себе молча затирает дубли.
  const seen = new Set();
  for (const [, token, colon] of raw.matchAll(/("(?:[^"\\]|\\.)*")(\s*:)?/g)) {
    if (!colon) continue;
    const key = JSON.parse(token);
    assert.ok(!seen.has(key), 'Дубль ключа ' + key);
    seen.add(key);
  }
  for (const [key, value] of Object.entries(data)) {
    assert.ok(typeof value === 'string' && value.trim(), 'Пустое значение или не строка: ' + key);
    assert.ok(/[А-Яа-яЁё]/.test(value) || allowed(value, source), key + ' без кириллицы: ' + value);
  }
  checkCorrections(ns, data, 1);
  return data;
}

const unzip = (...args) => execFileSync('unzip', args, { maxBuffer: 1 << 27 });
const entries = jar => unzip('-Z1', jar).toString().split(/\r?\n/);

function readEntry(jar, path) {
  let raw = unzip('-p', jar, path).toString().replace(/^\uFEFF/, '');
  if (path === 'fabric.mod.json') {
    // У EMF и ETF в description есть сырые переносы строк. Экранируем управляющие
    // символы только внутри строк метаданных, словари разбираем строго.
    raw = raw.replace(/"(?:[^"\\]|\\.)*"/g, token =>
      token.replace(/[\x00-\x1f]/g, char => JSON.stringify(char).slice(1, -1)));
  }
  return JSON.parse(raw);
}

function single(files, prefix) {
  const matches = files.filter(path => path.startsWith(prefix) && path.endsWith('.jar'));
  assert.equal(matches.length, 1, 'Нужен один jar ' + prefix + ', найдены: ' + matches.join(', '));
  return matches[0];
}

function dictionaries(ns, source, t) {
  if (!source.jar) return { en: json(lang(ns, 'en_us')), ru: {} };
  const mod = join(mods, single(readdirSync(mods), source.jar));
  let jar = source.original ? original : mod;
  if (source.nested) {
    const entry = single(entries(jar), source.nested);
    const build = join(core, 'build');
    mkdirSync(build, { recursive: true });
    const temp = mkdtempSync(join(build, 'lang-'));
    t.after(() => rmSync(temp, { recursive: true, force: true }));
    const bytes = unzip('-p', jar, entry);
    jar = join(temp, 'nested.jar');
    writeFileSync(jar, bytes);
  }
  assert.equal(readEntry(source.original ? mod : jar, 'fabric.mod.json').id, source.id ?? ns);
  const dir = 'assets/' + ns + '/lang/';
  return {
    en: readEntry(jar, dir + 'en_us.json'),
    ru: entries(jar).includes(dir + 'ru_ru.json') ? readEntry(jar, dir + 'ru_ru.json') : {},
  };
}

const tokens = value => (value.match(/%%|%(?:\d+\$)?(?:\d+)?(?:\.\d+)?[sdf]|§./g) ?? []).sort();

const tasks = chapters.flatMap(ch => ch.quests.flatMap(q => q.tasks))
  .filter(task => task.type === 'item' && !task.item.startsWith('minecraft:'));

function checkBook(ns, translations) {
  for (const task of tasks) {
    const [mod, id] = task.item.split(':');
    if (mod !== ns) continue;
    const name = translations['item.' + ns + '.' + id] ?? translations['block.' + ns + '.' + id];
    assert.ok(name, 'Нет имени для ' + task.item);
    assert.equal(task.title, name + (task.count > 1 ? ' ×' + task.count : ''), task.id + ' ' + task.item);
  }
}

function coverage(ns, ours, { en, ru }, source) {
  checkCorrections(ns, ru, 0);
  checkBook(ns, { ...ru, ...ours });
  const missing = [];
  for (const [key, text] of Object.entries(en)) {
    // Create дополняет описания инструментов схемы пустыми строками-разделителями.
    if (key.startsWith('create.schematic.tool.') && text === '') continue;
    // В окне подтверждения ETF три пустые строки зарезервированы под длинные переводы.
    if (text === '' && /^config\.entity_texture_features\.skin_editor\.overlays\.(?:-2|-1|0)_extra_space_for_other_lang$/.test(key)) continue;
    if (Object.hasOwn(ours, key)) continue;
    if (!Object.hasOwn(ru, key) || (ru[key] === text && /[a-z]/i.test(text) && !allowed(text, source))) {
      missing.push(key);
    }
  }
  assert.deepEqual(missing, [], 'Нет перевода: ' + missing.join(', '));
  for (const [key, value] of Object.entries(ours)) {
    assert.ok(Object.hasOwn(en, key), 'Нет в en_us: ' + key);
    assert.ok(!Object.hasOwn(ru, key) || ru[key] === en[key] || Object.hasOwn(corrections[ns] ?? {}, key), 'Уже переведено модом: ' + key);
    assert.deepEqual(tokens(value), tokens(en[key]), 'Подстановки и коды: ' + key);
    assert.equal(value.split('\n').length, en[key].split('\n').length, 'Переносы: ' + key);
  }
}

test('SBS Core: все русские словари зарегистрированы и загружаются после исходных модов', () => {
  // В 0.169 ModPackResourcesUtil передаёт сортировщику сначала id из списка, затем id владельца.
  const before = json(join(resources, 'fabric.mod.json')).custom['fabric:resource_load_order'].before;
  assert.ok(Array.isArray(before));
  for (const { item } of tasks) assert.ok(Object.hasOwn(sources, item.split(':')[0]), item);
  for (const ns of readdirSync(assets)) {
    if (existsSync(lang(ns, 'ru_ru'))) assert.ok(Object.hasOwn(sources, ns), 'Добавьте в таблицу: ' + ns);
  }
  for (const [ns, source] of Object.entries(sources)) {
    if (source.noOverrides) assert.ok(!existsSync(lang(ns, 'ru_ru')), 'Не нужен словарь SBS Core: ' + ns);
    if (source.jar) assert.ok(before.includes(source.id ?? ns), 'Нет порядка загрузки для ' + ns);
  }
});

for (const [ns, source] of Object.entries(sources)) {
  // При noOverrides достаточно перевода самого мода. Его покрытие проверяем наравне с прочими.
  if (!source.noOverrides) test(ns + ': русский словарь', () => translation(ns, source));
  // Без локальных jar регистрируем только проверки, которым хватает файлов репозитория.
  if (source.jar && !mods) continue;
  test(ns + ': покрытие и формат', t => {
    if (source.original) assert.ok(original, 'Укажите TLR_AETHER_SOURCE вместе с TLR_MODS');
    const ours = source.noOverrides ? {} : json(lang(ns, 'ru_ru'));
    coverage(ns, ours, dictionaries(ns, source, t), source);
  });
}
