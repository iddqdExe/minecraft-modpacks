# Совместимость с Vulkan-рендерером (MC 26.3)

Обновлено: 12.12.2026. Статусы: ✅ работает · ⚠️ проверить · ❌ несовместимо.

| Мод / пак | Источник | Лицензия | Статус | Заметки |
|---|---|---|---|---|
| Aetherium (SpxceBod) | CurseForge, GitHub | LGPL-3.0 | ✅ | Загрузчик шейдеров для встроенного Vulkan. Fabric и NeoForge, нужен Sodium 0.9.2+. В фундаменте 0.1.4 (закреплена). Шейдерпаки читает из папки `shaderpacks`; по описанию работает с Distant Horizons |
| Ethereal – Vulkan Shader | только CurseForge | ARR | ✅ | Шейдерпак под Aetherium 0.1.1+. Проверен на стенде: профиль ENCHANTED, около 115 FPS в 2560×1417. Опционально Distant Horizons 3.3.4. В Sodium выключить Use Fog Occlusion, иначе мир обрезается ~96 блоками в Незере и под водой (фундамент делает это конфигом при первой установке). В публичный .mrpack не попадёт |
| Iris, OptiFine, другие шейдерные моды | — | — | ❌ | Не ставятся рядом с Aetherium |
| Lunar Client | — | — | ❌ | Принудительно включает OpenGL |
| Voxy | Modrinth | ARR | ❌ | Требует OpenGL 4.6 |
| Create Fly (Create 6.0.9 на Fabric) | Modrinth, CurseForge | CC0 | ✅ с `modpacks-compat` 1.1.0+ | 6.0.9-3 на стенде стартует на Vulkan: Flywheel не находит OpenGL и уходит на бэкенд `off` (без ускорения). Без заплатки с Ethereal подвижные части (шестерни, валы, колёса) рисуются мимо G-буфера: на фоне неба — чёрные, на фоне земли — полупрозрачные. Причина: свои пайплайны Create (`entity_block_*`, `glowing`, `additive`, `cube`) сопоставлены с программами шейдера только для Iris (`IrisPipelinesMixin`), для Aetherium — нет. Наш `modpacks-compat` дописывает их в таблицу Aetherium, в логе: «Пайплайны Create сопоставлены с программами Aetherium: 18 из 18». Заплатка опирается на закрытые поля Aetherium: после обновления Aetherium проверять эту строку. Светящиеся части Create (`glowing`) рисуются программой блоков без полной яркости — у Aetherium нет аналога `BLOCK_ENTITY_BRIGHT` из Iris; на стенде не проверены |
| Distant Horizons | Modrinth | LGPL-3.0 | ✅ | Работает на Vulkan вместе с Ethereal, но выключает ванильный туман на границе прорисовки, и дальний мир обрывается резко. Ещё выключает облака, плавное появление чанков и улучшенную прозрачность. Из фундамента убран 11.12.2026 |
| Entity Culling | Modrinth | tr7zw Protective | ✅ | Проверен на стенде: мобы и сундуки не пропадают. Вмешивается в отрисовку сущностей; Create-шкивы — в белый список |
| Punchy! | Modrinth, CurseForge | ARR | ✅ | Проверен на стенде. Меняет отрисовку рук и предметов от первого лица |
| Not Enough Animations | Modrinth | tr7zw Protective | ✅ | Проверен на стенде вместе с Punchy. Меняет позы модели игрока |
| Entity Model Features + Entity Texture Features | Modrinth | LGPL-3.0 (EMF) | ✅ | Проверены на стенде с Fresh Animations и шейдером. Подменяют модели мобов; с ними Fresh Animations |
| Essential | Modrinth, CurseForge | ARR | ⚠️ | Рисует косметику на модели игрока; Aetherium 0.1.2 исправлял её отрисовку. На стенде меню работает на Vulkan; хостинг с другом не проверен |
| Smithing Progression | CurseForge, Modrinth | ARR на Modrinth, CC0 в jar | ⚠️ | Свои рендеры: фонари с подсветкой руд, пояс на модели игрока, анимации. На стенде (The Long Road) стартует на Vulkan, новый мир без ошибок; рендер отдельно не проверяли. С Not Enough Animations падает при запуске; в The Long Road исправлено нашей заплаткой `modpacks-compat` (см. packs/the-long-road/README.md) |
| ImmediatelyFast | Modrinth | LGPL-3.0 | ⚠️ | Настройки завязаны на OpenGL (проверка ошибок GL, фреймбуферы) |
| More Culling | Modrinth | GPL-3.0 | ⚠️ | Вмешивается в рендер блоков; требует Cloth Config |
| Xaero's Minimap / World Map | Modrinth | ARR | ⚠️ | Свой рендер карты. Не ставить вместе с XaeroPlus |
| True Ending | Modrinth | своя (в сборки можно) | ✅ | Проверен на стенде 12.12.2026 с Ethereal: частицы и эффекты боя с драконом, лучи кристаллов рисуются, падений нет |
| Assorted Chests + Assorted Level Upgrades | Modrinth | GPL-3.0 | ✅ | Свой рендер сундуков. Проверен на стенде 12.12.2026 с Ethereal: медный, аметистовый, алмазный, незеритовый сундуки рисуются, крышка открывается |

Правило: мод со своим рендером проверяем на Vulkan до включения в сборку и записываем результат сюда.
Стенд для проверки — фундамент `packs/_base`, для модов The Long Road — `packs/the-long-road`.

## Стенд
Игровой ПК: Windows 11, NVIDIA GeForce RTX 4080 SUPER, драйвер 621.47 (Vulkan 1.4.357). Лаунчер — Modrinth App,
dev-инстансы `base-dev` и `sbs-dev` (см. docs/dev-setup.md).

## Прогоны
| Дата | Что | Результат |
|---|---|---|
| 11.12.2026 | Фундамент целиком (37 файлов, 124 мода вместе с вложенными) — запуск до главного меню | На OpenGL и на Vulkan стартует без падений. Aetherium на Vulkan включает функции видеокарты. Мир, шейдер и анимации проверены отдельным прогоном ниже |
| 11.12.2026 | Tectonic 3.1.0+beta3 + Terralith | ❌ не запускается: бета объявляет `breaks: terralith`. Релиз 3.0.32 работает |
| 11.12.2026 | Фундамент в мире (`stand-1`, творческий режим): шейдер Ethereal, рельеф, структуры, Незер и Энд, анимации, Entity Culling, удобства | ✅ всё работает, падений нет. С Ethereal около 115 FPS в 2560×1417 при лимите 120. В логе: ошибки в структуре Hamlet от Dungeons and Taverns (опечатка в блоке, нет части `hamlet/jockey`); Lithium и Aetherium переписывают один метод `PalettedContainer` — проблем не замечено |
| 11.12.2026 | Distant Horizons 3.3.4 с Ethereal | Работает, но без тумана на границе прорисовки дальний мир обрывается резко → DH убран из фундамента |
| 11.12.2026 | Step By Step (`sbs-dev`): слой прогрессии поверх фундамента | Стартует на Vulkan, мир создаётся без ошибок. Smithing Progression + Not Enough Animations — падение при запуске (см. packs/step-by-step/README.md) |
| 11.12.2026 | Create Fly 6.0.9-3, плоский творческий мир, без шейдера и с Ethereal | Без шейдера работает. С Ethereal подвижные части рисуются неправильно → в сборку не берём до форка |
| 11.12.2026 | Create Fly 6.0.9-3 + `modpacks-compat` 1.1.0, тот же мир владельца, Ethereal | ✅ 18 из 18 пайплайнов сопоставлены. Шестерни и валы анфас непрозрачные и освещены на фоне неба и земли, отбрасывают тени; движущаяся постройка на подшипнике (доски и стекло) рисуется правильно. Ошибок в логе нет. `improvedTransparency:false`, поэтому OIT-варианты пайплайнов Create не задействованы |
| 12.12.2026 | The Long Road (`sbs-dev`) + Chunky, spark, Clumps, Polymorph+, End Remastered, True Ending, Assorted Chests и Level Upgrades; новый мир, Ethereal | ✅ стартует, мир создаётся без ошибок. Сундуки Assorted ставятся и улучшаются на месте (ванильный → медный → аметистовый), содержимое сохраняется. Глаза End Remastered рисуются, брошенный глаз летит с частицами. В Энде дракон True Ending (300 HP), частицы рисуются. Chunky: 441 чанк за 4 с; spark: 20 TPS. Музыка True Ending не грузится — ошибка `pack.mcmeta` мода |
