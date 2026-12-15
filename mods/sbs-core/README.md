# SBS Core

Правила сборки The Long Road для Fabric 26.3. Собрать мод можно из этого каталога командой `./gradlew build`. Готовый jar появится в `build/libs/`.

В `assets/<пространство>/lang/ru_ru.json` хранится [русский перевод модов The Long Road](../../packs/the-long-road/README.md#решения). Проверка из корня хаба — `node --test packs/the-long-road/tests/lang.test.mjs`.

## Русский интерфейс книги

С версии 0.6.0 SBS Core поставляет [русский перевод](src/main/resources/assets/corerpg_quests/lang/ru_ru.json) интерфейса [Core RPG - Quests Engine 1.0.2](https://modrinth.com/mod/ywtf09FK/version/vYyHpLx8). Он охватывает книгу заданий, экран партии, награды, настройки и редактор. Названия глав и тексты заданий находятся в конфигурации книги `config/corerpg_quests/book/` в самой сборке.

Исходный файл `assets/corerpg_quests/lang/en_us.json` принадлежит NightBeam Studio, © 2026. Русский перевод выполнен для The Long Road и распространяется на условиях Apache-2.0. В jar SBS Core входят [лицензия](src/main/resources/META-INF/licenses/corerpg_quests/LICENSE) и [уведомление об авторстве и переводе](src/main/resources/META-INF/licenses/corerpg_quests/NOTICE). Код SBS Core остаётся под [лицензией MIT](LICENSE).

### Проверка перевода

Нужны Python 3.11 или новее и jar из `download.url` файла `packs/the-long-road/pack/mods/core-rpg-quests-engine.pw.toml`. Из каталога мода выполните команду, указав путь к скачанному jar.

```powershell
py -3.12 -B tests/test_corerpg_ui.py C:/Temp/corerpg_quests-fabric-26.3-1.0.2.jar -v
```

Тест сверяет хеш с packwiz, проверяет оба набора ключей, подстановки и коды форматирования. Если в следующей версии появится встроенный перевод, в SBS Core должны остаться только недостающие ключи. Для общего запуска `unittest discover` укажите путь к jar в `CORERPG_QUESTS_JAR`. Если файл packwiz находится в другой рабочей копии, укажите путь к нему в `CORERPG_QUESTS_PIN`.

## Партии и клики в Core RPG

В SBS Core 0.6.1 клиентский миксин переносит очистку областей клика в начало отрисовки фона
на экранах партии и редактора фильтров. Заплатка включается только с Core RPG 1.0.2.
При обновлении Core RPG сначала проверьте, осталась ли ошибка.

С версии 0.6.2 игрок без читов может принять или отклонить приглашение в чате. Действия партии,
названия которых заняты ванилью, доступны через `/team party join <id>`, `/team party leave`
и `/team party list`. Остальные игровые команды сохраняют имена Core RPG. Ванильные ветки
и `/team server` по-прежнему требуют уровня 2. Список и подсказки обычного игрока показывают
открытые партии и его собственную. Подробные сведения доступны только о своей команде.

После изменения партии сервер дополняет штатную рассылку в конце тика. Каждому игроку
он отправляет его состояние и список открытых партий. В списке видны идентификатор,
имя, цвет и число участников. Все исправления Core RPG отключаются при смене версии мода.

## True Ending

Клиент SBS Core 0.6.2 при чтении метаданных ресурспака [True Ending 1.1.4d](https://modrinth.com/datapack/true-ending)
от limesplatus убирает устаревшие поля форматов из потока в памяти. Серверный датапак и его оверлеи
загружаются как прежде. Музыка читается из оригинального jar. [Лицензия автора](https://github.com/limesplatus/Vanilla-Refresh/wiki/License).

## Проверки совместимости

Для проверки без окна укажите пути к локальным jar. Каждый набор JUnit подключается независимо.

```powershell
$env:CORERPG_QUESTS_JAR = 'C:/Temp/corerpg_quests-fabric-26.3-1.0.2.jar'
$env:TRUE_ENDING_JAR = 'C:/Temp/tru.e-ending-1.1.4d.jar'
.\gradlew.bat --priority low --max-workers=2 build
.\gradlew.bat --priority low --max-workers=2 --no-configuration-cache -PpartyGameTest runGameTest
```

Вместо переменных окружения можно использовать `-PcoreRpgJar=...` и `-PtrueEndingJar=...`.
Без этих путей обычная сборка не требует внешних модов. Fabric Loader JUnit проверяет исходный
и преобразованный байткод Core RPG, загрузку паков True Ending, звуковых событий и файлов OGG.
Отдельный серверный GameTest требует только jar Core RPG. Он проверяет права, работу ванильных
команд сборки, приглашения и содержимое пакетов для участников и наблюдателя перед отправкой.
