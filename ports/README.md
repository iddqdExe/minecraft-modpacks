# Реестр наших модов, заплаток и портов

Всё живёт в хабе, в `mods/<мод>/` — отдельные репозитории не заводим (решение 11.12.2026). Готовые jar
публикуем в GitHub Releases хаба с тегом `<мод>-<версия>` и подключаем в сборки через `packwiz url add`:
ссылки на github.com разрешены в формате Modrinth.

Перед стартом порта проверяем лицензию: порт и публикация — только для открытых лицензий,
моды под All Rights Reserved — только с разрешения автора. У порта сохраняем лицензию и авторство оригинала.

| Мод | Где остановился | Лицензия | Что делаем | Зачем | Репозиторий | Статус |
|---|---|---|---|---|---|---|
| Create Fly | 26.3 есть; на Vulkan стартует (Flywheel без ускорения) | CC0 | (1) ✅ отрисовка под шейдером Aetherium — без форка, миксином в Modpacks Compat 1.1.0 (строка ниже); (2) ускорение Flywheel на Vulkan — по возможности; (3) хуки прогрессии: уровень бура, поведение вентилятора, чёрные списки рецептов | The Long Road: обязательная эпоха механики | — | (1) решено 11.12.2026; форк пока не нужен |
| Modpacks Compat (свой мод) | — | MIT; MixinSquared — MIT | Smithing Progression × NEA: отменяет `NeaLanternMixin` (ищет `lanternItems` в `HeldItemHandler`, а в NEA 1.12 поле в `LanternAnimation`) и повторяет его на `LanternAnimation`; `NeaHoldingMixin` работает и не трогаем. Create × Aetherium (с 1.1.0): дописывает 18 пайплайнов Create в таблицу `PipelinePrograms` Aetherium с программами похожих пайплайнов игры — как `IrisPipelinesMixin` Create делает для Iris | The Long Road: NEA вместе со Smithing Progression; Create с шейдером | `mods/modpacks-compat` | 1.1.0, проверен на стенде |
| ModernFix | 26.1.2 | LGPL-3.0 | порт на 26.3 | фундамент: загрузка и память | — | кандидат |
| EMI | 1.21.1 | MIT | порт на 26.3 | фундамент: альтернатива JEI/REI | — | кандидат |
| YUNG's Better Dungeons | 26.1.2 | LGPL-3.0 | порт на 26.3 вместе с YUNG's API | фундамент: данжи без новых мобов | — | кандидат; остальные моды YUNG's проверить |
| Regions Unexplored | 26.1.x | MIT | порт на 26.3 | ещё биомы, если Terralith не хватит | — | по желанию |
| Better With Time | 1.21.1 | CC BY-NC-SA 4.0 | порт на 26.3 | The Long Road: техника в духе BTW | — | кандидат |
| BTWR (Better Than Wolves: Remastered) | 1.21.1 | CC-BY-4.0 | порт нужных модулей на 26.3 | The Long Road: механики BTW | — | кандидат |
