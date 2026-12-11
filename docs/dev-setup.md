# Рабочее место на игровом ПК (Windows)

Здесь разрабатываем и тестируем сборки. Команды — для PowerShell.

## 1. Программы
```powershell
winget install --id Git.Git -e
winget install --id Modrinth.ModrinthApp -e
winget install --id GoLang.Go -e
```
packwiz ставим через Go — в **новом** окне терминала:
```powershell
go install github.com/packwiz/packwiz@latest
packwiz --help
```
Если `packwiz` не находится, добавь `%USERPROFILE%\go\bin` в PATH.
Вместо Go можно скачать готовый exe со сборок packwiz на nightly.link и положить его в папку из PATH.

## 2. Репозиторий
```powershell
mkdir $HOME\Projects -Force; cd $HOME\Projects
git clone https://github.com/iddqdExe/minecraft-modpacks.git
cd minecraft-modpacks
git config user.name iddqdExe
git config user.email 216099119+iddqdExe@users.noreply.github.com
```
- Репозиторий публичный: автор коммитов — адрес noreply GitHub, задаём его только для этого репозитория.
  Личная почта в историю попасть не должна.
- Не клонируй в «Документы» или на «Рабочий стол», если их синхронизирует OneDrive.
- При первом `git push` Git for Windows сам откроет окно входа в GitHub.
- Переводы строк не трогаем: `.gitattributes` уже запрещает git их менять, иначе ломаются хэши packwiz.

## 3. Стенд: заводим packwiz-части
На ПК у packwiz есть доступ к Modrinth и CurseForge, поэтому сборки заводим здесь.
```powershell
cd packs\_base\pack
# дальше — команды из packs\_base\README.md, раздел «Как собрана packwiz-часть»
```
Готово — коммитим и пушим:
```powershell
cd ..\..\..
git add .
git commit -m "Фундамент: packwiz-часть"
git push
```

## 4. Инстансы в Modrinth App
Держим два инстанса на сборку:

| Инстанс | Ссылка для установщика | Зачем |
|---|---|---|
| dev | `http://localhost:<порт>/pack.toml` | видит правки сразу, без коммита |
| play | `https://raw.githubusercontent.com/iddqdExe/minecraft-modpacks/main/packs/<сборка>/pack/pack.toml` | то, что уже в GitHub; так же подключается друг |

Репозиторий публичный, поэтому ссылка на GitHub работает без входа. Play-инстанс видит только то, что уже запушено.

Порт у каждой сборки свой, чтобы `packwiz serve` нескольких сборок работали одновременно:

| Сборка | Порт | dev-инстанс |
|---|---|---|
| Фундамент (`_base`) | 8080 | `base-dev`; `base-fresh` — для проверки первой установки |
| The Long Road | 8081 | `sbs-dev` |

Инстансы лежат в `%APPDATA%\ModrinthApp\profiles\<инстанс>`.

Настройка инстанса:
1. «+» → Create instance → Custom setup: имя (например, `base-dev`), загрузчик Fabric, версия игры 26.3,
   Loader version → Other → версия из `pack.toml`. Java 25 Modrinth App скачивает сам.
2. Скачать `packwiz-installer-bootstrap.jar` со страницы
   https://github.com/packwiz/packwiz-installer-bootstrap/releases и положить в папку инстанса
   `%APPDATA%\ModrinthApp\profiles\<инстанс>\`. Можно скопировать из уже настроенного инстанса.
3. Инстанс → Settings → Launch hooks → Customize → поле Pre-launch:
   ```
   "$INST_JAVA" -jar packwiz-installer-bootstrap.jar <ссылка из таблицы>
   ```
   Кавычки вокруг `$INST_JAVA` обязательны. Modrinth App разбирает строку по правилам POSIX-оболочки,
   и без кавычек обратные слэши в пути к Java пропадут. Хук запускается из папки инстанса,
   а если он завершится с ошибкой, игра не стартует.
4. Первый запуск: в новом инстансе сборка сама кладёт `options.txt` с Vulkan, и игра сразу стартует на нём.
   Если `options.txt` в инстансе уже был, Aetherium покажет «Aetherium needs Vulkan» → Switch to Vulkan and Quit →
   запустить ещё раз. Настройка сохраняется в `options.txt` (`preferredGraphicsBackend:"vulkan"`).
5. Если при установке часть файлов не скачалась (окно Failed file downloads, обычно таймаут сети) —
   Cancel launch и запустить ещё раз: скачанное уже не перекачивается.

- Моды в инстансе ставит и обновляет только packwiz. Кнопки обновления и удаления модов в Modrinth App не трогаем:
  packwiz-installer при запуске вернёт свои файлы, а версия, поставленная через Modrinth App, останется рядом —
  получатся дубли модов.
- Запасной вариант — Prism Launcher (`winget install --id PrismLauncher.PrismLauncher -e`): та же команда
  в Settings → Custom commands → Pre-launch command, jar — в папку `minecraft` инстанса.

## 5. Цикл разработки
1. В папке `pack/` нужной сборки запускаем `packwiz serve -p <порт>` и держим окно открытым.
2. Меняем моды и конфиги (`packwiz mr add ...` и т. д.), запускаем dev-инстанс — установщик подтягивает изменения.
3. Всё работает — `packwiz refresh`, коммит, push. play-инстанс и друг получат изменения при следующем запуске.

## 6. Общие датапаки
Источник — `datapacks/<имя>` в корне репозитория. Какие датапаки нужны сборке, перечислено в
`packs/<сборка>/datapacks.txt`. После правки датапака запускаем из корня репозитория:
```
bash tools/sync-datapacks.sh
```
Скрипт копирует датапаки в `packs/<сборка>/pack/datapacks/` (без `.md`) и делает `packwiz refresh`.
Копию в сборке руками не правим — она перезаписывается. Global Packs подключает её к каждому новому миру.

Проверка shared-lives: в `sbs-dev` создать мир «Выживание», «Сложно» — датапак подключится сам.

## 7. Свои моды (`mods/`)
Каждый мод — отдельный Gradle-проект в `mods/<мод>/` (пример — `mods/modpacks-compat`).
1. В папке мода: `./gradlew build`. В первый раз Gradle скачает себя, JDK 25 (Temurin, в `~/.gradle/jdks`)
   и файлы Minecraft — несколько минут. Ставить Java руками не нужно, хватит любой Java 17+ для запуска wrapper.
2. Готовый jar — в `mods/<мод>/build/libs/`. Для проверки до релиза кладём его прямо в `mods` dev-инстанса:
   packwiz-installer не трогает файлы, которых нет в его индексе.
3. Релиз: GitHub Release хаба с тегом `<мод>-<версия>` и jar, затем в сборке `packwiz url add <ссылка на jar>`.
- Если wrapper обрывает загрузку по таймауту (медленная сеть), архив Gradle можно докачать curl с продолжения
  в `~/.gradle/wrapper/dists/...` и сверить с `.sha256` на services.gradle.org.

## 8. Claude на ПК
- Сессия Claude Code в папке репозитория: читает `CLAUDE.md`, может запускать packwiz, git и Gradle.
  Для разработки — самый удобный вариант.
- Или чат в приложении Claude на ПК с подключённой папкой репозитория.

Папка на Mac после переезда устаревает. 11.12.2026 история хаба переписана (адреса авторов заменены на noreply),
поэтому на Mac один раз:
```
git fetch origin
git reset --hard origin/main
git config user.name iddqdExe
git config user.email 216099119+iddqdExe@users.noreply.github.com
```
`reset --hard` выбрасывает незакоммиченные правки на Mac — если они есть, сначала сохрани их отдельно.
Дальше перед работой — `git pull`.
