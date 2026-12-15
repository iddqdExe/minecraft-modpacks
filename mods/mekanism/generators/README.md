# Mekanism Generators · Fabric 26.3

Модуль `mekanismgenerators` собирается в отдельный `mekanism-generators-<версия>.jar`.
Для запуска ему требуется `mekanism-fabric` той же версии `10.8.0-alpha.fabric.4` с точкой входа
`mekanism:module`. Версия до знака `+` отличает эту пару от ядра 3e и отдельного шага 4. Зависимости Fabric перечислены в [метаданных](src/port/resources/fabric.mod.json).
Версия порта экспериментальная.

С `10.8.0-alpha.fabric.4` в Mod Menu есть отдельная кнопка настроек Generators.
[GeneratorsClientFabric](src/port/java/mekanism/port/generators/GeneratorsClientFabric.java)
регистрирует `ConfigurationScreen` Forge Config API Port рядом с исходной клиентской точкой входа.
Все три файла относятся к серверу. Чтобы изменить настройки генераторов, снаряжения или хранилищ,
загрузите одиночный мир. При сборке исправляется название модуля в русском заголовке `generators.toml`.
[Проверка обоих экранов](../README.md#настройки-в-mod-menu) запускается вместе с ядром.

## Исходники и границы порта

- [Ревизия ядра](../tools/REVISION) и Generators совпадает. [MIT](original/LICENSE),
  Aidan C. Brady и [участники Mekanism](original/README.md). Лицензии, авторство и адрес ревизии входят в оба jar.
- [Импорт](import.py) сохраняет 612 файлов из архива, включая исходные ресурсы, готовые данные,
  генератор данных, интеграции Athena, EMI и JEI. Пропущен служебный каталог `.cache`.
  [SHA-256 каждого файла](original.sha256) соответствуют дереву до адаптаций в коммите `9f120db5`.
  На Windows в следующем коммите удалён второй пустой перевод `ry_UA.json`, оставлен `ry_ua.json`.
- В компиляцию входят 141 из 147 файлов Java в `original/src/generators/java`.
  [Список исключений](generators.gradle) охватывает регистрацию генератора данных, настройку меню NeoForge,
  неиспользуемый FuelAssemblyBakedModel и три файла псевдонимов для просмотра рецептов.
  Генератор данных и внешние интеграции не запускаются.
- Код машин и структур остаётся в [оригинале](original/src/generators/java/mekanism/generators).
  [Адаптеры Fabric](src/port/java/mekanism/port/generators) подключают исходный конструктор к шине ядра,
  загружают две модели OBJ ветряка и регистрируют его модель предмета. В сборке четыре модели вёдер NeoForge
  заменяются ванильными с отдельной маской и цветами исходных жидкостей.
- Известные ограничения клиента включают контур выделения лопастей, внешнюю модель солнечного модуля
  MekaSuit и обрезку экрана деления при малой высоте окна. Для него уменьшите масштаб интерфейса
  или увеличьте окно. Не проверены удалённый сервер, совместимость
  с чужими ресурс-паками, полный цикл зажигания термоядерного реактора и все дополнительные вкладки.

## Проверка

Из `mods/mekanism` с JDK 25 и окружением [ядра](../README.md) выполните следующие команды.
Архив в `build/upstream.zip` требуется только для повторной сверки импорта. Скрипт выводит хеш
исходного дерева Git и не меняет рабочий индекс.

```powershell
py -3 generators/import.py build/upstream.zip
git rev-parse 9f120db5:mods/mekanism/generators/original
.\gradlew.bat build validateAccessWidener
.\gradlew.bat runGameTest -PupstreamGameTest
.\gradlew.bat runGameTest -PgeneratorsGameTest=data
.\gradlew.bat runGameTest -PgeneratorsGameTest=energy
.\gradlew.bat runGameTest -PgeneratorsGameTest=structures
```

`build` включает проверку ресурсов, состава и зависимости jar через `verifyGeneratorsJar`.
Сервер авторских тестов загружает Generators для исходной ветки `validateSideConfigs`.
Собственные [GameTest](src/gametest/java/mekanism/generators/gametest) выполняются отдельно.
XML каждого прогона находится в `build/gametest/generators-<набор>/reports/results.xml`.

| Набор | Проверки |
|---|---|
| data | 152 файла данных до и после перезагрузки, включая 35 рецептов, 39 достижений и 49 тегов. Три вызова `/reload` меняют, убирают и восстанавливают параметры топлива работающего газового генератора |
| energy | Две солнечные установки, ветряк, биогенератор, газовый и тепловой генераторы передают FE через универсальный кабель в металлургический наполнитель |
| structures | Сборка, разборка и восстановление трёх конструкций, пар, деление, аварийная остановка, защита окружения при отменённом взрыве, сопротивление вспомогательного блока, вкладки и SCRAM через стекло с проверкой расстояния и замены блока |

На выделенном для проверки экране запускайте `.\gradlew.bat runClient -PgeneratorsClientTest`.
[Клиентский тест](src/clientTest/java/mekanism/generators/gametest/GeneratorsClientTest.java)
создаёт локальный мир, проверяет синхронизацию ротора, жидкости, девять основных экранов,
44 модели предметов и 126 вариантов блоков ядра. Биогенератор через базовый универсальный кабель
питает дробилку до получения грязной железной пыли. Тест открывает реактор через стекло на дальней
стене, нажимает Activate и SCRAM и сверяет состояния с сервером. Снимки сохраняются в `build/generators-client/screenshots`. Для воспроизведения проверки Vulkan выберите
`preferredGraphicsBackend:"vulkan"` в `build/generators-client/options.txt` и поместите в
`build/generators-client/mods` закреплённые в `packs/_base` Sodium 0.9.4 и Aetherium 0.1.4.
В чистом каталоге тест запускается с настройками игры по умолчанию.
Для интерактивного запуска используйте
`.\gradlew.bat runClient -Pgenerators`.
