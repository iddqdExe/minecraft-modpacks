# Mekanism 10.8.0 alpha · Fabric 26.3

Порт ядра для эпохи 7 The Long Road. Проверяем в локальной сборке. Ветка `codex/mek-final`
включает базу `36700d19` из `codex/mek-combined` — шаг 4 и отдельный [модуль Generators](generators/README.md) с исправлением
перезагрузки топлива (`49ac6018`), [переработку ×4 и ×5](src/deepGameTest/README.md) (`31534aee`),
игровые события (`bb47cb56`), [хранилища](src/storageGameTest) (`bb8871b1`) и [JEI](#jei) (`057174bd`).
В интеграцию также вошли [механизмы](src/machineryGameTest) (`f2b9bdf5`),
изменения JEI (`914a1c1a`), [рендер мира](#рендер-мира) (`793f34f5`)
и [меню блоков](src/screenGameTest) (`16586dc1`).
Серверные проверки также охватывают [металлургический наполнитель](original/src/main/java/mekanism/common/tile/machine/TileEntityMetallurgicInfuser.java),
генерацию руд, сети и линию ×3 на исходных машинах и фабриках.
На шаге 4 в `runClient` на Vulkan проверены открытие 11 экранов и смена рецептов по сети.
Полный клиент The Long Road с шейдером проверяется отдельно.

## Происхождение

- [Исходники Mekanism для NeoForge 26.3.0.119](https://github.com/mekanism/Mekanism/tree/376915142d5d18596127dcb0a3e1f656e1b26e17),
  [MIT](original/LICENSE), [авторы](original/README.md). Чистый импорт в `d5a0a6de:mods/mekanism/original`,
  9 632 файла, 24 938 512 байт. Фильтр [import-upstream.py](tools/import-upstream.py) сверяет ZIP и
  [SHA-256 каждого файла](tools/original.sha256). Для повторной проверки доступен
  `python tools/import-upstream.py build/upstream.zip --tree`. Ожидается дерево `ce826b608fb4f5a6f2965b8f4b85242eeaaaf5f5`.
- Шимы из Oritech под CC0, коммит `b9c8afe0`. [Происхождение всех 73 файлов](tools/oritech.tsv)
  с хешами до и после смены имён. [Загрузчик data maps](src/port/java/mekanism/port/neo/registries/datamaps)
  написан для этого порта. Изменения хаба под [MIT](LICENSE).
- Источники Gradle — `original/src/api/java`, `original/src/main/java`, `src/port/java`, `src/jei/java`.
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

## Настройки в Mod Menu

С `10.8.0-alpha.fabric.4` [клиент ядра](src/port/java/mekanism/port/core/client/MekanismClientFabric.java)
регистрирует `ConfigurationScreen` через `ConfigScreenFactoryRegistry` Forge Config API Port.
У [Generators](generators/README.md) своя кнопка. В главном меню доступны общие и клиентские настройки ядра
и настройки запуска. Для серверных настроек загрузите одиночный мир. При изменении настроек запуска
экран предложит перезапустить игру. Изменения записываются при выходе из раздела файла.
Для русского интерфейса The Long Road использует словари порта и SBS Core 0.6.3.

[Клиентский тест](generators/src/configTest/java/mekanism/generators/gametest/ConfigScreensTest.java)
запускается отдельно из `mods/mekanism`. Укажите путь к Mod Menu 21.0.3 для Fabric 26.3.

```powershell
.\gradlew.bat --max-workers=2 runClient "-PconfigScreenTest=C:/local/modmenu-21.0.3.jar"
```

Стенд подключает три словаря из соседнего проекта SBS Core только в тестовом jar. Он проверяет обе кнопки
через `ModsScreen`, доступность разделов до загрузки мира и открытие «Настроек клиента» на русском.
Снимки обоих экранов и клиентского раздела сохраняются в `build/config-client/screenshots`.

## Временные исключения из компиляции

Компилируются 372 из 374 файлов API и 1 694 из 1 752 файлов main. Ядро и API оригинала содержат
ссылки на клиентские типы в общих классах, включая описания категорий рецептов.
[Список 148 ссылок в 61 классе](tools/client-links.tsv) проверяет `verifyInfuserJar`.
Добавление ссылки или оставшаяся после удаления запись ломает проверку. Классы клиентских
точек входа и миксинов проверяются отдельно от общих. Прямые обращения к OpenGL запрещены во всём jar.

1. В API вне компиляции `mekanism/api/integration/emi/**` (адаптер EMI и описание пакета).
   Изменена сигнатура API доступа, временно убран метод `IMekanismAccess.emiHelper()`.
   Интеграция [JEI](#jei) подключается отдельной точкой входа Fabric.
2. Из общего ядра исключён `mekanism/common/registries/MekanismDatapackRegistries.java`.
   Это регистрация ключей генератора данных. Вместо запуска генератора используются готовые данные авторов.
   В `DatapackRegistryUtils` отложены две фабрики ключей biome/structure modifiers NeoForge.
3. [Точный перечень 57 временно исключённых клиентских файлов](tools/client-exclusions.txt) читает Gradle.
   Основные группы — регистрация клиента NeoForge, заменённые загрузчики моделей, рендер брони и HUD,
   экраны предметов и Robit, кнопки книги рецептов. Для блоков ядра зарегистрированы
   все 59 типов меню, включая выбор частоты QIO, настройки цифрового шахтёра и статистику котла и матрицы.
   [Сверка с оригиналом](tools/check-machine-screens.mjs) учитывает общий экран нескольких машин
   и сравнивает регистрации с `MekanismContainerTypes`, `ClientRegistration` и списком исключений.
   Блок `loom.mods` объединяет классы и ресурсы ядра в запусках из исходников. Без этого
   сканер `@ContainerSync` видит только ресурсы, и клиент не получает показания мультиблоков.
   [Клиентский тест Generators](generators/README.md) проверяет питание дробилки от биогенератора,
   44 модели предметов и 126 вариантов блоков. Взаимодействия внутри каждого меню проверены частично.
   [Преобразование ресурсов](tools/client-models.gradle) сохраняет оригиналы в исходном дереве.
   Расширенные категории книги (27 значений) требуют отдельного переноса, вкладка отключена через Mekanism. Для состояния кнопок используется `RecipeBookType.FURNACE`.
   Цвет и дальность тумана модуля ночного зрения изменяются в клиентском MekanismFogMixin после FogRenderer.setupFog.
   Модели модулей и дополнительные взаимодействия экипировки подключены частично.
4. Генератор данных не запускается. Generators, Tools, Additions и прочие внешние интеграции
   вне объёма импорта ядра.

## JEI

Оригинальный плагин 10.8.0 из `src/integration/jei/main` того же среза перенесён в [src/jei](src/jei).
Чистый импорт в `a8279e45` включает 46 файлов Java и службу `IMekanismJEIHelper`.
У [плагина](src/jei/java/mekanism/client/recipe_viewer/jei/MekanismJEI.java) собственная точка входа
`jei_mod_plugin`. JEI Fabric 31.25.0.136 и MezzConfig 0.7.3 опциональны и поставляются отдельно.
При компиляции нужен только API JEI. В обычном `runClient` и `build` runtime JEI отсутствует.

Список всех 30 категорий и контрольные количества для линии железа приведены в
[JeiIndex](src/jeiGameTest/java/mekanism/port/tests/JeiIndex.java). Для жидкости сохраняются
компоненты и количество, 1 mB равен 81 капле Fabric. Химикаты имеют собственный тип ингредиента.
У расходуемого за тик реагента показан расход за базовое время работы машины, как в оригинале.
Фактический расход зависит от настроек и улучшений.
Для бойлера сервер передаёт карту нагретых теплоносителей перед синхронизацией рецептов,
если клиент с JEI зарегистрировал приёмник. Карта действует до отключения и обновляется при
`/reload`. Она используется только при построении исходных рецептов бойлера.
Для переноса предмета в наполнитель
или камеру очистки нужный реагент должен уже находиться в баке. Автозаливка баков, перенос
в фабрики и переход с экрана ремонта Robit не реализованы. Генераторы здесь не регистрируются.

Отдельный стенд [jei.gradle](jei.gradle) сверяет SHA-512 обоих файлов из The Long Road.
Для автономного запуска нужны проверенные `build/jei-libs/jei.jar` и `build/jei-libs/mezz_config.jar`.
При наличии сети их готовит `prepareJeiTestMods -PjeiGameTest`.

```powershell
.\gradlew.bat jeiGameTestJar jeiCodecTest -PjeiGameTest
.\gradlew.bat runGameTest -PjeiGameTest
.\gradlew.bat runGameTest -PcheckWorldData -PjeiGameTest
.\gradlew.bat runClient -PjeiGameTest
```

Параметр `-PjeiGameTest` добавляет JEI и MezzConfig на тестовый сервер с теми же сценариями.
Миры и XML этого сервера лежат отдельно в `build/jei/build/gametest`, в том числе `server` и `data`.
Первые три команды работают без окна. Обычный `test` проверяет изоляцию ядра без JEI.

Оконный тест подключает отдельный наблюдающий плагин в `build/gametest/jei`.
Он сверяет 1 627 исходных машинных рецептов с поиском JEI, создаёт макеты и открывает страницы
категорий. Вместе со сценарием `LateRecipe` проверяется смена расхода перегретого натрия в
бойлере после перезагрузки данных. Перенос в меню проверяется через API JEI и инвентари на сервере.
Без JEI используется прежний `runClient -PscreenGameTest`.

## Рендер мира

[Регистрации Fabric](src/port/java/mekanism/port/core/client/WorldRenderers.java) дополняют 10 прежних рендереров
энергоячеек и баков ещё 42 типами блок-сущностей. Список всех 52 проверяется по исходному `ClientRegistration`.
Для 22 передатчиков [загрузчик](src/port/java/mekanism/port/core/client/TransmitterGeometry.java) читает группы
из исходных OBJ и MTL при загрузке ресурсов. Он рассчитан на четырёхугольные грани и материалы этих моделей.
Геометрия стыков берётся из данных передатчика, содержимое передаётся рендереру отдельно.
Скины Robit используют атлас блоков и две исходные модели, для неизвестной формы используется базовая.
[Эффекты](src/port/java/mekanism/port/core/client/WorldEffects.java) включают пять фабрик частиц, пламя,
молнии, лазер, эффекты SPS и выделение блоков. Рендер брони, превью Robit в меню и HUD здесь не подключаются.

Для отдельного [стенда Fabric](src/renderGameTest/java/mekanism/render/RenderGameTest.java)
используйте `runClient -PrenderGameTest`, для улучшенной прозрачности добавьте `-PrenderOit`.
Только этот стенд выбирает Vulkan в `build/render-client/options.txt`.
Проверьте фактический бэкенд в строке `Using graphics backend` журнала. Кадры в
`build/render-client/screenshots` перезаписываются при следующем запуске. Стенд строит сети,
разрывает и восстанавливает трубу, перезагружает ресурсы, собирает динамический бак и включает модуль зрения.
Это отдельный мир без модов и шейдеров сборки The Long Road.

## Тесты авторов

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
- Четыре дополнительных GameTest порта проверяют сравнение `DeferredHolder` с предметом,
  порядок размещения шаблонов, команды панели QIO и две сети на границе чанков.
  Они не входят в 71 сценарий авторов.

## Подписки без источника событий

`EventCoverageTest` сверяет этот список с подписками и публикациями в байткоде ядра и шимов.
Подписок без источника не осталось. Модуль ночного зрения получает параметры тумана
через клиентский миксин.

## Хуки и события NeoForge

| Хук или событие NeoForge | Замена на Fabric | Проверка | Что осталось |
| --- | --- | --- | --- |
| `TransactionHelper.openTransactionSafe` | Выбор самой глубокой открытой транзакции Fabric | `StorageTest`, `TransferBridgeTest` | Сторонние сети на стенде |
| `TypedInstance.is(Holder)` | `TypedInstanceMixin` сравнивает значения, если один из связанных holder — `DeferredHolder` | `deferredItemIdentity`, обе стороны и стек модуля с патчем | Обычные holder сравнивает Minecraft |
| `TagsUpdatedEvent` и пустой химикат | `ChemicalLifecycle`, сервер, теги и отключение | `ChemicalLifecycleTest`, `MekanismDataTest` | Одиночная игра, удалённое подключение и Essential |
| `LevelEvent.Load` клиентского мира | `ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE` при входе и смене измерения (10.8.0-alpha.fabric.3). Без него `PlayerState` у игрока, подключённого к чужому миру, оставался без мира и падал на джетпаке, маске или гравимодуле | Сборка, `EventCoverageTest` | Игра вдвоём через Essential |
| `BlockCapabilityCache`, bounding | `BlockApiCache`, наблюдатели до потери валидности | `cachedHandlesRespectDisabledSides`, `boundingBlockTracksMainAndSides` | Крупные многоблочные установки |
| `onLoad`, выгрузка чанка | События загрузки блочных сущностей обеих сторон и выгрузки чанка сервера | `reloadIntermediary`, `inaccessibleNotUnloaded`, `middleChunkTransitions`, `persistentWorld` | Выгрузка на клиенте |
| `IEventBus`, отмена и приоритет | Фазы Fabric, однократная подписка объекта на шину | `EventBusTest`, `EventCoverageTest` | Сторонние подписчики |
| `EntityTickEvent.Post` | После `tick` и `rideTick` в ServerLevel. Доза игрока по-прежнему обновляется через `PlayerTickEvent.Post` | `exposure` | Случайные эффекты дозы |
| `EntityInvulnerabilityCheckEvent` | Результат базовой проверки неуязвимости с учётом тега радиации | `radiationImmunity` | Отдельная проверка Robit |
| `LivingIncomingDamageEvent` | После разрешения Fabric, до щита. Модификатор MekaSuit получает остаток после ванильной брони | `scuba`, `armor` | Комбинации со сторонней бронёй |
| `LivingFallEvent` | Сервер перед расчётом урона с учётом последнего импульса | `fall` | Взаимодействие с другими модами движения |
| `LivingJumpEvent` | После успешного прыжка, включая клиентское предсказание | `jump` | Ввод BOOST на клиенте |
| `PlayerEvent.BreakSpeed` | После ванильных множителей, позиция в пределах вызова из `getDestroyProgress` | `mining` | Удалённый клиент |
| `RightClickBlock` | `UseBlockCallback` до `FirstUse`, раздельные решения для блока и предмета на сервере и клиенте | `cardboard`, `ClientUseMixinTest` | Реальный ввод и сторонние гаечные ключи |
| Синхронизация рецептов | Согласование кодеков при входе и обновление индекса перед рассылкой Fabric | `MekanismDataTest`, `LateRecipe` при отказе и успехе `/reload` | Для нового рецепта кодек нужен на обеих сторонах при входе |
| `DataMapsUpdatedEvent` | Серверный `DataMaps` требует объект `values`, журналирует ошибку и пропускает слой целиком | `DataMapLoaderTest`, `MekanismDataTest` | Синхронизация с клиентом |
| Шесть `add_features` для руд и соли | `BiomeModifications`, тег `#mekanism:spawn_ores`, шаг `UNDERGROUND_ORES` | `normalOrePlacement` | Совместный стенд с Terralith и Tectonic |
| Изменение стороны capability | `SideNotifications` объединяет направления на время обработки `PacketBatchConfiguration` | `powahRediscoversInputAfterSidePacket`, `batchResetNotifiesEachNeighborOnce` | Другие моды на стенде |
| `BlockMekanism.getPistonPushReaction` | `MachinePushReactionMixin`, запрет сдвига блоков с блочной сущностью | `machineRotationAndMovement` | Правила перемещения самого Create на стенде |
| `BlockMekanism.rotate(state, level, pos, rot)` | Ванильный `rotate` вызывает тот же `AttributeStateFacing` | `machineRotationAndMovement` | Вращение в составе конструкции Create |
| `BlockBounding.getExplosionResistance` | `BoundingResistanceMixin` берёт сопротивление основного блока, вклад жидкости остаётся ванильным | `boundingBlockTracksMainAndSides`, `GeneratorsStructuresTests.boundingResistance` | Специальные калькуляторы других модов |
| `IStateFluidLoggable.getPickupSound` | `StatefulBucketPickup` и `BucketSoundMixin` выбирают звук по состоянию до забора жидкости | `bucketSoundUsesOriginalFluid` | Звук на клиенте |
| `FluidUtil.tryPickupFluid` | `PickupJournal` резервирует позицию, проверяет результат забора и при отмене восстанавливает источник | `pickupIsTransactional` | Произвольные реализации `BucketPickup` не поддерживаются |
| Команды меню блоков | Сверка экземпляра в `MekanismContainer`, дальности и доступа к машине | `dashboardMenuTarget`, `serverMenuMovesItemsAndRejectsStaleActions` | Удалённое подключение |

### Линия и мир

- [Размещения](src/port/java/mekanism/port/core/OreGeneration.java) получены из исходных типов жил и соли.
  Используются кодеки `ResizableOreFeature` и `ResizableDiskFeature` и провайдеры авторов.
  Генерация действует в новых чанках. Обработчик ретрогенерации и его команда отключены.
- [Сети](src/lineGameTest/java/mekanism/port/tests/NetworkTests.java) работают через Fabric Transfer API,
  Team Reborn Energy и мост химикатов. Для пяти базовых кабелей проверены 40 000 FE и поровну
  по 1 500 FE двум получателям. Соединение и разрыв дают по шесть вызовов соседей,
  смена стороны через `PacketSideData` даёт один, повтор без изменений и простой дают ноль.
  Сброс всех типов передачи на наполнителе уведомляет шесть разных соседей по одному разу.
  Базовые трубы забирают 250 mB воды и 750 единиц кислорода за тик. На 19-м тике насос
  добывает 1 000 mB воды. При стандартной настройке насоса источник сохраняется с включённым
  `water_source_conversion` и исчезает с выключенным.
  `middleChunkTransitions` проверяет разделение при переходе 32 → 33, объединение при 33 → 32,
  затем настоящую выгрузку и загрузку среднего чанка. После обоих объединений в кабеле
  остаётся 48 000 FE, в трубе — 24 000 единиц кислорода.
- [Линия](src/lineGameTest/java/mekanism/port/tests/ProductionTests.java) питается от энергоячейки через кабели.
  Насос получает энергию отдельно. Сепаратор из 2 mB воды выдаёт 2 водорода и 1 кислород.
  Из одного блока железной руды получаются 3 комка, 3 грязные пыли, 3 пыли и 3 слитка.
  За электролиз ведра и обработку руды списывается 14 800 FE. Расход газа зависит от штатного
  `randomizedConsumption`. Проверяется сохранение кислорода, включая долю сети, водорода и энергии через NBT.
- Фабрики плавки обрабатывают 3, 5, 7 и 9 предметов за 200 тиков. Для дробилки проверены
  базовые 200 тиков по 8 FE, с восемью ускорителями 20 тиков по 800 FE, после добавления
  восьми улучшений энергии 20 тиков по 80 FE. Обогащение трёх единиц сырого железа даёт 4 пыли.

### Оставшиеся ограничения

- Data maps пока загружаются только на сервере.
- Забор жидкости поддерживает обычный `LiquidBlock`, блоки Mekanism с `StatefulBucketPickup`
  и осушаемые `SimpleWaterloggedBlock`. Сам забор происходит внутри транзакции, звук — после
  подтверждения. Откат восстанавливает состояние блока и бака. Побочные эффекты чужих
  обработчиков изменения мира журнал не отменяет.
- `BlockBase` регистрирует `AttributeCustomPathType` через Fabric `LandPathTypeRegistry`.
  Поведение мобов у сформированных многоблочных установок ещё нужно проверить.
- Временно общие с печью настройки книги рецептов. Состояние кнопок и категории нужно разделить
  перед включением вкладок.

## Повторение проверок

В каталоге `mods/mekanism` с JDK 25 в `JAVA_HOME` и Node.js 22.
Версии Fabric Loader, Fabric API, Forge Config API Port и Team Reborn Energy в [gradle.properties](gradle.properties).
Проверка Oritech требует наличия объекта исходного коммита в локальной истории.

Для обычного сервера, проверок данных и линии нужны `powah.jar` и `cloth-config.jar`.
По умолчанию `prepareGameTestMods` использует `build/gametest-libs` и при наличии сети
может загрузить недостающие файлы. Для автономной сборки можно указать каталог вне `build`,
например `.\gradlew.bat build --offline -PgameTestModsDir=C:/local/mek-tests`.
В таком режиме каталог используется только для чтения. Задача каждый раз сверяет SHA-256 Powah
и SHA-512 Cloth Config из [build.gradle](build.gradle), при отсутствии или несовпадении
останавливает запуск. Остальные файлы каталога в стенд не попадают.

```powershell
node tools/import-oritech.mjs
node tools/test-convert-data.mjs --reference original
node tools/verify-upstream.mjs
node tools/check-machine-screens.mjs
.\gradlew.bat compileMekanismApi validateAccessWidener portTest
.\gradlew.bat compileJava verifyMekanismData processResources
.\gradlew.bat runGameTest -PcheckWorldData
.\gradlew.bat runGameTest -PworldgenGameTest
.\gradlew.bat runGameTest -PlineGameTest
.\gradlew.bat runGameTest -PdeepGameTest
.\gradlew.bat runGameTest -PdeepGameTest -Pcheckpoint=save
.\gradlew.bat runGameTest -PdeepGameTest -Pcheckpoint=resume
.\gradlew.bat runGameTest -PeventGameTest
.\gradlew.bat runGameTest -PstorageGameTest
.\gradlew.bat runGameTest -PstorageGameTest=save
.\gradlew.bat runGameTest -PstorageGameTest=resume
.\gradlew.bat runGameTest -PmachineryGameTest
.\gradlew.bat runGameTest -PmachineryGameTest=save
.\gradlew.bat runGameTest -PmachineryGameTest=resume
.\gradlew.bat test upstreamTest jar verifyInfuserJar
.\gradlew.bat runGameTest -PupstreamGameTest
.\gradlew.bat runGameTest
.\gradlew.bat runGameTest -Pcheckpoint=save
.\gradlew.bat runGameTest -Pcheckpoint=resume
```

Среди приёмочных сценариев есть регрессия передачи пустых ячеек запаса сборщика.
`test` проверяет 16 приёмочных и 13 дополнительных сценариев, `portTest` — 24 проверки адаптеров.
Полный `build` включает оба набора, `upstreamTest`, обычные 20 GameTest и проверку содержимого jar
(7 319 исходных ресурсов, включая преобразованные, два для вёдер и служба JEI, всего 7 322).
Без JEI серверы используют отдельные миры под `build/gametest`. Для каждой пары `save` и `resume`
нужны один и тот же чистый HEAD, каталог мира и набор модов. У каждого запуска свой XML в `reports`.
Клиентские тесты без запуска игры компилируют `gametestClasses -PscreenGameTest`,
`generatorsClientTestJar -PgeneratorsClientTest`, `jeiGameTestJar -PjeiGameTest`
и `renderGameTestJar -PrenderGameTest` по отдельности. Для варианта с OIT добавьте
`-PrenderOit` к последней команде. Режим прозрачности проверяется только при запуске клиента.

- `deep` запускает [11 проверок глубокой переработки](src/deepGameTest/README.md) без Generators
  и Powah. В `deep-checkpoint` две JVM проверяют паузу в середине кристаллизации и выход
  пяти слитков после повторной загрузки мира.
- `storage` запускает [14 проверок хранилищ](src/storageGameTest/java/mekanism/port/storage),
  включая диски QIO, права, маршрутизацию, выгрузку чанка, личный сундук, бак и матрицу.
  В `storage-world` [отдельный сценарий](src/storageGameTest/java/mekanism/port/storage/WorldTests.java)
  сохраняет и заново загружает частоты и содержимое, включая 4 294 967 297 предметов одного типа.
  Фазу задаёт значение `-PstorageGameTest`, добавлять `-Pcheckpoint` не нужно.
- `events` запускает [восемь проверок игровых событий](src/eventGameTest/java/mekanism/port/tests/GameplayTests.java)
  с обработчиками ядра и без дополнительных модов стенда. Тестовый миксин считает реальные вызовы
  `RadiationEntity.update` без подмены выдачи дозы. `ClientUseMixinTest` проверяет только загрузку
  преобразованного класса клиента в JUnit. Оконная проверка экипировки и кликов не проводилась.
- `machinery` запускает [11 проверок](src/machineryGameTest/java/mekanism/port/machinery/MachineryTests.java)
  Digital Miner, Robit, телепортов и команд. Охвачены опыт руды и потеря энергии Robit при уроне выше его запаса здоровья.
  В `machinery-world` две JVM проверяют выгрузку и восстановление механизмов, заряда, частоты и груза.
  Фазу задаёт `-PmachineryGameTest=save` или `-PmachineryGameTest=resume` без `-Pcheckpoint`.
- `data` проверяет 1 968 рецептов, отсутствие неполных рецептов, 2 063 достижения, data map,
  holder химиката и индекс синхронизации крафта, переплавки и типов Mekanism до и после `/reload`.
  В пакете `mekanism_gametest` намеренно ошибочны два слоя. При запуске и после перезагрузки
  ожидается по две ошибки. Для `sonic_boom` сохраняется 0,75, для водорода — 2 FE.
- `worldgen/<UUID>` создаёт новый обычный мир с зерном 0. Проверяются размещения по всем биомам
  и фактические высоты в 73 чанках побережья и гор, включая оба варианта каждой руды.
- `line` запускает 19 тестов сетей, обработки и блоков. В `upstream` дополнительно проверяются возврат
  груза в пути (`sendsBackToHome*`) и выгрузка чанка (`reloadIntermediary`, `inaccessibleNotUnloaded`).
- `upstream` запускает 71 тест авторов и 4 регрессии порта. Gradle сверяет имена сценариев в XML.
- Оконная проверка запускается отдельно командой `.\gradlew.bat runClient -PscreenGameTest`.
  Для Vulkan в `build/gametest/screens/options.txt` нужны строки `version:5023`,
  `preferredGraphicsBackend:"vulkan"` и `guiScale:2`. Убедиться в выборе бэкенда по строке
  `Using graphics backend Vulkan` в журнале. Без номера версии Minecraft может сбросить настройку.
  Fabric создаёт выделенный сервер в той же JVM. [Стенд](src/screenGameTest/java/mekanism/port/tests/MachineFixtures.java)
  ставит машины и пять мультиблоков. [Проверка](src/screenGameTest/java/mekanism/port/tests/MachineMenuChecks.java)
  открывает каждое меню через серверное взаимодействие с блоком, сверяет текущий контейнер, его ID,
  права и блочную сущность. Кнопки нажимаются в экране, изменения проверяются на сервере и клиенте.
  Варианты включают четыре фабрики разных уровней и два персональных хранилища. На стенде
  без питания сверяются реагенты, рецепты предпросмотра, 5 000 мБ рассола на выходе испарителя,
  статистика матрицы и котла. В резистивном нагревателе тест вводит 731 FE/т и подтверждает ввод.
  `LateRecipe` намеренно отклоняет первую перезагрузку и проверяет доставку нового рецепта при второй.
  На том же соединении проверяются повторное открытие, состояние машин и исходные 11 экранов шага 4.
  Команда `node tools/check-machine-screens.mjs build/client.log` принимает сохранённый вывод Gradle,
  сопоставляет оба прохода с оригинальными регистрациями и PNG из `build/gametest/screens/screenshots`.
- `server` использует Powah и Cloth Config с проверкой хешей. В двух запусках save/resume
  к обычным тестам добавляется 21-й. Нужны чистое дерево, тот же рабочий каталог и одинаковый HEAD в обеих JVM.
  Помимо `checkpoints/infuser.nbt` проверяется повторное открытие мира. В `world-position.txt`
  записаны только ревизия и координаты. Вторая JVM загружает машину из чанка,
  проверяет состояние на 100-м тике и завершает операцию. Результаты лежат в `reports/*.xml`.
