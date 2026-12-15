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

## Клики в Core RPG

В SBS Core 0.6.1 клиентский миксин переносит очистку областей клика в начало отрисовки фона
на экранах партии и редактора фильтров. Заплатка включается только с Core RPG 1.0.2.
При обновлении Core RPG сначала проверьте, осталась ли ошибка.

Чтобы проверить заплатку без запуска игры, укажите тот же jar, что и для проверки перевода.

```powershell
.\gradlew.bat --priority low --max-workers=2 test "-PcoreRpgJar=C:/Temp/corerpg_quests-fabric-26.3-1.0.2.jar"
```

Вместо параметра можно задать `CORERPG_QUESTS_JAR`. Проверки в `src/coreRpgTest` сверяют порядок вызовов
в Minecraft и Core RPG, затем загружают оба класса через Fabric Loader JUnit без инициализации
и проверяют байткод после применения миксина. Без пути к jar Gradle запускает только обычные тесты.
