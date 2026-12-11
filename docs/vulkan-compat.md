# Совместимость с Vulkan-рендерером (MC 26.3)

Обновлено: 11.12.2026. Статусы: ✅ работает · ⚠️ проверить · ❌ несовместимо.

| Мод / пак | Источник | Лицензия | Статус | Заметки |
|---|---|---|---|---|
| Aetherium (SpxceBod) | CurseForge, GitHub | LGPL-3.0 | ✅ | Загрузчик шейдеров для встроенного Vulkan. Fabric и NeoForge, нужен Sodium 0.9.2+. В фундаменте 0.1.4 (закреплена). Шейдерпаки читает из папки `shaderpacks`; по описанию работает с Distant Horizons |
| Ethereal – Vulkan Shader | только CurseForge | ARR | ✅ | Шейдерпак под Aetherium 0.1.1+. Опционально Distant Horizons 3.3.4. В Sodium выключить Use Fog Occlusion, иначе мир обрезается ~96 блоками в Незере и под водой. В публичный .mrpack не попадёт |
| Iris, OptiFine, другие шейдерные моды | — | — | ❌ | Не ставятся рядом с Aetherium |
| Lunar Client | — | — | ❌ | Принудительно включает OpenGL |
| Voxy | Modrinth | ARR | ❌ | Требует OpenGL 4.6 |
| Create Fly (Create 6.0.9 на Fabric) | Modrinth, CurseForge | CC0 | ⚠️ | Своя копия Flywheel на прямом OpenGL; жёсткая привязка к OpenGL в перезагрузке ресурсов роняет игру на другом бэкенде. Готовый патч только под VulkanMod. С шейдерами Flywheel-ускорение отключается |
| Distant Horizons | Modrinth | LGPL-3.0 | ⚠️ | По FAQ рисует через OpenGL или Vulkan; Ethereal заявляет поддержку 3.3.4. В фундаменте 3.3.4 закреплена, хотя на Modrinth уже 3.4.1 |
| Entity Culling | Modrinth | tr7zw Protective | ⚠️ | Вмешивается в отрисовку сущностей; Create-шкивы — в белый список |
| Punchy! | Modrinth, CurseForge | ARR | ⚠️ | Меняет отрисовку рук и предметов от первого лица |
| Not Enough Animations | Modrinth | tr7zw Protective | ⚠️ | Меняет позы модели игрока |
| Entity Model Features + Entity Texture Features | Modrinth | LGPL-3.0 (EMF) | ⚠️ | Подменяют модели мобов; с ними Fresh Animations |
| Essential | Modrinth, CurseForge | ARR | ⚠️ | Рисует косметику на модели игрока; Aetherium 0.1.2 исправлял её отрисовку |
| ImmediatelyFast | Modrinth | LGPL-3.0 | ⚠️ | Настройки завязаны на OpenGL (проверка ошибок GL, фреймбуферы) |
| More Culling | Modrinth | GPL-3.0 | ⚠️ | Вмешивается в рендер блоков; требует Cloth Config |
| Xaero's Minimap / World Map | Modrinth | ARR | ⚠️ | Свой рендер карты. Не ставить вместе с XaeroPlus |

Правило: мод со своим рендером проверяем на Vulkan до включения в сборку и записываем результат сюда.
Стенд для проверки — фундамент `packs/_base`.

## Стенд
Игровой ПК: Windows 11, NVIDIA GeForce RTX 4080 SUPER, драйвер 621.47 (Vulkan 1.4.357). Лаунчер — Modrinth App,
dev-инстанс `base-dev` (см. docs/dev-setup.md).

## Прогоны
| Дата | Что | Результат |
|---|---|---|
| 11.12.2026 | Фундамент целиком (37 файлов, 124 мода вместе с вложенными) — запуск до главного меню | На OpenGL и на Vulkan стартует без падений. Aetherium на Vulkan включает функции видеокарты. Мир, шейдер, DH и анимации ещё не проверяли |
| 11.12.2026 | Tectonic 3.1.0+beta3 + Terralith | ❌ не запускается: бета объявляет `breaks: terralith`. Релиз 3.0.32 работает |
