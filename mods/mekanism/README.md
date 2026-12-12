# Mekanism 10.8.0 alpha · Fabric 26.3

Порт ядра для эпохи 7 The Long Road на ветке `port/mekanism`. В сборку не добавлен.
Сейчас компилируются исходные API и ядро, включая [металлургический наполнитель](original/src/main/java/mekanism/common/tile/machine/TileEntityMetallurgicInfuser.java).
На 12.12.2026 пройдены точки 3a–3d. Исходная машина прошла 20 серверных GameTest,
включая питание через кабель Powah, и 16 приёмочных JUnit. Клиент и Vulkan не проверены.

## Происхождение

- [Исходники Mekanism для NeoForge 26.3.0.119](https://github.com/mekanism/Mekanism/tree/376915142d5d18596127dcb0a3e1f656e1b26e17),
  [MIT](original/LICENSE), [авторы](original/README.md). Чистый импорт в `d5a0a6de:mods/mekanism/original`,
  9 632 файла, 24 938 512 байт. Фильтр [import-upstream.py](tools/import-upstream.py) сверяет ZIP и
  [SHA-256 каждого файла](tools/original.sha256). Для повторной проверки доступен
  `python tools/import-upstream.py build/upstream.zip --tree`. Ожидается дерево `ce826b608fb4f5a6f2965b8f4b85242eeaaaf5f5`.
- Шимы из Oritech под CC0, коммит `b9c8afe0`. [Происхождение всех 73 файлов](tools/oritech.tsv)
  с хешами до и после смены имён. [Загрузчик data maps](src/port/java/mekanism/port/neo/registries/datamaps)
  написан для этого порта. Изменения хаба под [MIT](LICENSE).
- Источники Gradle — `original/src/api/java`, `original/src/main/java`, `src/port/java`.
  Старый прототип остаётся в `src/main` до следующего ревью, в сборке не участвует.
  Исторические результаты прототипа к этой версии неприменимы.
- Оригинальные компоненты, меню и рецепты остаются в ядре. [Примечания к рецептам и сети](tools/recipe-port.md).
  [Преобразователь](tools/convert-data.mjs) пишет в `build/converted-data` без изменения исходных ресурсов.
  [Манифест](tools/resources.tsv) связывает исходные файлы с путями и SHA-256 в jar.
  Добавлены 34 перевода тегов на русский, приоритет у перевода авторов.
  Одинаковые пустые `ry_UA.json` и `ry_ua.json` сведены к одному пути в нижнем регистре
  из-за коллизии на Windows. Обе записи проверяются по дереву импорта.
- В [ModContainer](src/port/java/mekanism/port/fml/ModContainer.java) тип SYNCED сопоставлен с SERVER
  Forge Config API Port для синхронизации с клиентом. LOCAL соответствует COMMON.
  При запуске серверного GameTest созданы девять файлов в `config/Mekanism/*.toml`, в том числе
  `machine-storage.toml` и `machine-usage.toml`.

## Временные исключения 3b, сохраняющиеся на 3d

Компилируются 372 из 374 файлов API и 1 476 из 1 752 файлов main. Ядро и API оригинала содержат
ссылки на клиентские типы в общих классах, включая описания категорий рецептов.
[Список 148 ссылок в 61 классе](tools/client-links.tsv) проверяет `verifyInfuserJar`.
Добавление ссылки или оставшаяся после удаления запись ломает проверку. Классы клиентских
точек входа и миксинов проверяются отдельно от общих. Прямые обращения к OpenGL запрещены во всём jar.

1. В API вне компиляции `mekanism/api/integration/emi/**` (адаптер EMI и описание пакета).
   Для JEI используется только API 31.25.0.136 при компиляции.
2. Из общего ядра исключён `mekanism/common/registries/MekanismDatapackRegistries.java`.
   Это регистрация ключей генератора данных. Вместо запуска генератора используются готовые данные авторов.
   В `DatapackRegistryUtils` отложены две фабрики ключей biome/structure modifiers NeoForge.
3. [Точный перечень 275 временно исключённых клиентских файлов](tools/client-exclusions.txt) читает Gradle.
   Основные группы — регистрация клиента NeoForge, загрузчики моделей, часть рендера мира, экипировки и машин,
   прочие экраны и кнопки книги рецептов. Рабочий набор оставляет оригинальный `GuiMetallurgicInfuser`.
   Расширенные категории книги (27 значений) требуют отдельного переноса, вкладка отключена через Mekanism. Для состояния кнопок используется `RecipeBookType.FURNACE`.
   Эффекты тумана, молнии, модели модулей и дополнительные взаимодействия экипировки пока подключены частично.
4. Генератор и тесты авторов импортированы. Подключение `original/src/test` и `original/src/gameTest`
   отложено до 3e. Generators, Tools, Additions и отдельные исходники внешних интеграций вне объёма этого импорта.

## Подписки без источника событий

`EventCoverageTest` сверяет этот список с подписками и публикациями в байткоде ядра и шимов.
Для каждого события указан путь относительно `mekanism.port`. Обработчики ядра ожидают подключения на шаге 6.

- `neo.event.tick.EntityTickEvent$Post` — радиация сущностей в `PlayerExposure`.
- `neo.event.entity.EntityInvulnerabilityCheckEvent` — неуязвимость игрока.
- `neo.event.entity.living.LivingIncomingDamageEvent` — входящий урон.
- `neo.event.entity.living.LivingFallEvent` — падение.
- `neo.event.entity.living.LivingEvent$LivingJumpEvent` — прыжок.
- `neo.event.entity.player.PlayerEvent$BreakSpeed` — скорость добычи.
- `neo.event.entity.player.PlayerInteractEvent$RightClickBlock` — взаимодействие с блоком.
- `core.client.ViewportEvent$ComputeFogColor` — цвет тумана, клиентский обработчик.
- `core.client.ViewportEvent$RenderFog` — плотность тумана, клиентский обработчик.

## Повторение проверок

В каталоге `mods/mekanism` с JDK 25 в `JAVA_HOME` и Node.js 22.
Версии Fabric Loader, Fabric API, Forge Config API Port и Team Reborn Energy в [gradle.properties](gradle.properties).
Проверка Oritech требует наличия объекта исходного коммита в локальной истории.

```powershell
node tools/import-oritech.mjs
node tools/test-convert-data.mjs --reference original
node tools/verify-upstream.mjs
.\gradlew.bat compileMekanismApi validateAccessWidener portTest
.\gradlew.bat compileJava verifyMekanismData processResources
.\gradlew.bat runGameTest -PcheckWorldData
.\gradlew.bat test jar verifyInfuserJar
.\gradlew.bat runGameTest
.\gradlew.bat runGameTest -Pcheckpoint=save
.\gradlew.bat runGameTest -Pcheckpoint=resume
```

`portTest` отдельно проверяет шимы. Приёмка — 16 JUnit в `test` и 20 серверных GameTest.
Для проверки всех 1 968 рецептов и 2 063 достижений выделен отдельный серверный тест в
`build/gametest/data`. Сценарии машины используют `build/gametest/server`, Powah и Cloth Config
с проверкой контрольных сумм. Задача проверяет XML каждого запуска. Для пары save/resume
нужно сохранить рабочий каталог между двумя JVM. Проверка использует `checkpoints/infuser.nbt`
и не покрывает повторное открытие всего сохранения мира. Полный `build` включает обычный серверный
GameTest. На 3d также прошли 18 отдельных JUnit для шимов, проверка class tweaker и сверка 7 319
ресурсов в jar. Реальное сетевое соединение клиента, перезагрузка через `/reload`, клиентская
синхронизация data maps и работа остальных машин требуют отдельной проверки.
