# Mekanism 10.8.0 alpha · Fabric 26.3

Порт ядра для эпохи 7 The Long Road на ветке `port/mekanism`. В сборку не добавлен.
Сейчас компилируются исходные API и ядро, включая [металлургический наполнитель](original/src/main/java/mekanism/common/tile/machine/TileEntityMetallurgicInfuser.java).
На 12.12.2026 владелец подтвердил 3a–3d. Проверки 3e идут в `port/mekanism-3e`.
Исходная машина прошла 20 серверных GameTest, включая питание через кабель Powah.
Проверка клиента в ветке [Generators](generators/README.md) охватывает экраны этого модуля.
Полная проверка клиента ядра и подключение к удалённому серверу остаются на шаг 4.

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
  После приёмки 3d прототип удалён. Источник ревизии для jar хранится в [tools/REVISION](tools/REVISION).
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

## Временные исключения из компиляции

Компилируются 372 из 374 файлов API и 1 476 из 1 752 файлов main. Ядро и API оригинала содержат
ссылки на клиентские типы в общих классах, включая описания категорий рецептов.
[Список 148 ссылок в 61 классе](tools/client-links.tsv) проверяет `verifyInfuserJar`.
Добавление ссылки или оставшаяся после удаления запись ломает проверку. Классы клиентских
точек входа и миксинов проверяются отдельно от общих. Прямые обращения к OpenGL запрещены во всём jar.

1. В API вне компиляции `mekanism/api/integration/emi/**` (адаптер EMI и описание пакета).
   Изменена сигнатура API доступа, временно убран метод `IMekanismAccess.emiHelper()`.
   Для JEI используется только API 31.25.0.136 при компиляции.
2. Из общего ядра исключён `mekanism/common/registries/MekanismDatapackRegistries.java`.
   Это регистрация ключей генератора данных. Вместо запуска генератора используются готовые данные авторов.
   В `DatapackRegistryUtils` отложены две фабрики ключей biome/structure modifiers NeoForge.
3. [Точный перечень 248 временно исключённых клиентских файлов](tools/client-exclusions.txt) читает Gradle.
   Основные группы — регистрация клиента NeoForge, загрузчики моделей, часть рендера мира, экипировки и машин,
   прочие экраны и кнопки книги рецептов. Рабочий набор оставляет оригинальный `GuiMetallurgicInfuser`.
   Расширенные категории книги (27 значений) требуют отдельного переноса, вкладка отключена через Mekanism. Для состояния кнопок используется `RecipeBookType.FURNACE`.
   Эффекты тумана, молнии, модели модулей и дополнительные взаимодействия экипировки пока подключены частично.
4. Генератор данных не запускается. Generators, Tools, Additions и отдельные исходники внешних
   интеграций вне объёма импорта ядра.

## Тесты авторов на 3e

- [Настройка Gradle](upstream-tests.gradle) использует 36 исходников из `original/src/test/java`.
  Из 77 JUnit выполняются 70. Все три свойства jqwik 1.10.2 запускаются в отдельной JVM
  по 100 000 примеров, без второго загрузчика классов Knot.
- Из 30 исходников `original/src/gameTest/java` получены все 71 сценарий. Регистрацию
  `MekanismTests` заменяет точка входа Fabric. [Адаптер](tools/prepare-upstream-games.mjs)
  создаёт копии в `build/generated/upstreamGames`. Сохраняются тела проверок, таймауты,
  структуры и группы. [Собственный testframework](src/upstreamGameTest/java/mekanism/port/testframework)
  использует ванильный GameTest и Fabric. Для порядка тиков блоки шаблона ставятся по Y, X, Z
  независимо от NBT. Библиотека NeoForge testframework в сборку не входит.
- [Исключения с именами методов и причинами](tools/upstream-test-exclusions.tsv).
  Семь JUnit в `TagMatchesTest` требуют `BabyType` из Additions. В этой ветке сервер авторских
  проверок загружает отдельный jar Generators, поэтому `validateSideConfigs` снова проверяет оба реестра.
  Тесты с отсутствующими ID намеренно вызывают сообщения о `mekanism:invalid`.
- Два дополнительных GameTest порта отдельно проверяют сравнение `DeferredHolder` с предметом
  и порядок размещения шаблонов. Они не входят в 71 сценарий авторов.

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

## Хуки и события NeoForge

| Хук или событие NeoForge | Замена на Fabric | Проверка | Что осталось |
| --- | --- | --- | --- |
| `TransactionHelper.openTransactionSafe` | Вложение во внешнюю транзакцию Fabric | `StorageTest`, `TransferBridgeTest` | Совместимость с другими кабелями |
| `TagsUpdatedEvent` и пустой химикат | `ChemicalLifecycle`, сервер, теги и отключение | `ChemicalLifecycleTest`, `MekanismDataTest` | Одиночная игра, удалённое подключение и Essential |
| `BlockBounding.getExplosionResistance` | `BoundingResistanceMixin`, сопротивление основной позиции | `GeneratorsStructuresTests.boundingResistance` | Специальные калькуляторы других модов |
| `BlockCapabilityCache`, bounding | `BlockApiCache`, наблюдатели до потери валидности | `cachedHandlesRespectDisabledSides` | Проверить многоблочные машины |
| `onLoad`, выгрузка чанка | События загрузки блочных сущностей обеих сторон и выгрузки чанка сервера | `reloadIntermediary`, `inaccessibleNotUnloaded`, `persistentWorld` | Клиентская проверка |
| `IEventBus`, отмена и приоритет | Фазы Fabric, проверка подписчиков | `EventBusTest`, `EventCoverageTest` | Девять обработчиков из списка выше |
| Синхронизация рецептов | `RecipeMapMixin`, конфигурационный пакет, Fabric Recipe API | `MekanismDataTest` до и после `/reload` | Проверить реальный обмен и новые сериализаторы при смене датапака |
| `DataMapsUpdatedEvent` | Серверный `DataMaps` | `DataMapLoaderTest`, `MekanismDataTest` | Синхронизация до клиентского стенда |
| Модификаторы биомов | Пока отсутствует | Проверяется только наличие ресурсов | Первым пунктом шага 4 подключить `BiomeModifications` |

### Оставшиеся ограничения шагов 4–6

- Генерация руд не работает. Шесть файлов `data/mekanism/neoforge/biome_modifier/*.json`
  (осмий, олово, свинец, уран, флюорит, соль) на Fabric не действуют.
- Data maps пока загружаются только на сервере. До клиентского стенда требуется синхронизация.
- Без замены остаются `BlockMekanism.getPistonPushReaction`
  (Create сможет двигать машины), `BlockMekanism.rotate(state, level, pos, rot)`,
  `BlockBase.getBlockPathType`, `EntityRobit.onDamageTaken`, `IStateFluidLoggable.getPickupSound`.
- Временно общие с печью настройки книги рецептов. Состояние кнопок и категории нужно разделить
  перед включением вкладок.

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
.\gradlew.bat test upstreamTest jar verifyInfuserJar
.\gradlew.bat runGameTest -PupstreamGameTest
.\gradlew.bat runGameTest
.\gradlew.bat runGameTest -Pcheckpoint=save
.\gradlew.bat runGameTest -Pcheckpoint=resume
```

`test` проверяет 16 приёмочных и 4 новых сценария, `portTest` — 18 прежних и 3 новых.
Полный `build` включает оба набора, `upstreamTest`, обычные 20 GameTest и сверку 7 319
ресурсов в jar. Все серверные прогоны изолированы под `build/gametest`.

- `data` проверяет 1 968 рецептов, отсутствие неполных рецептов, 2 063 достижения, data map,
  holder химиката и индекс синхронизации крафта и переплавки до и после `/reload`.
- `upstream` запускает 71 тест авторов и 2 регрессии порта. Gradle сверяет имена сценариев в XML.
- `server` использует Powah и Cloth Config с проверкой хешей. В двух запусках save/resume
  к обычным тестам добавляется 21-й. Нужно сохранить рабочий каталог и HEAD между JVM.
  Помимо `checkpoints/infuser.nbt` проверяется повторное открытие мира. В `world-position.txt`
  записаны только ревизия и координаты. Вторая JVM загружает машину из чанка,
  проверяет состояние на 100-м тике и завершает операцию. Результаты лежат в `reports/*.xml`.
