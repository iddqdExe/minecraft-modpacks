# Рабочее место на игровом ПК (Windows)

Здесь разрабатываем и тестируем сборки. Команды — для PowerShell.

## 1. Программы
```powershell
winget install --id Git.Git -e
winget install --id PrismLauncher.PrismLauncher -e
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
git config --global user.name "Твоё имя"
git config --global user.email "почта@от.github"
mkdir $HOME\Projects -Force; cd $HOME\Projects
git clone https://github.com/iddqdExe/minecraft-modpacks.git
cd minecraft-modpacks
```
- Не клонируй в «Документы» или на «Рабочий стол», если их синхронизирует OneDrive.
- При первом `git push` Git for Windows сам откроет окно входа в GitHub.
- Переводы строк не трогаем: `.gitattributes` уже запрещает git их менять, иначе ломаются хэши packwiz.

## 3. Стенд: заводим packwiz-части
На ПК у packwiz есть доступ к Modrinth и CurseForge, поэтому сборки заводим здесь.
```powershell
cd packs\_base\pack
# дальше — команды из packs\_base\README.md, раздел «Как завести packwiz-часть»
```
Готово — коммитим и пушим:
```powershell
cd ..\..\..
git add .
git commit -m "Фундамент: packwiz-часть"
git push
```

## 4. Инстансы в Prism Launcher
Держим два инстанса на сборку:

| Инстанс | Ссылка для установщика | Зачем |
|---|---|---|
| dev | `http://localhost:8080/pack.toml` | видит правки сразу, без коммита |
| play | `https://raw.githubusercontent.com/iddqdExe/minecraft-modpacks/main/packs/<сборка>/pack/pack.toml` | то, что уже в GitHub; так же подключается друг |

Настройка инстанса:
1. Создать инстанс: Minecraft 26.3, загрузчик Fabric (версия из `pack.toml`). Java 25 Prism предложит скачать сам.
2. Скачать `packwiz-installer-bootstrap.jar` со страницы
   https://github.com/packwiz/packwiz-installer-bootstrap/releases и положить в папку `minecraft` инстанса.
3. Настройки инстанса → Custom commands (Пользовательские команды) → Pre-launch command:
   ```
   "$INST_JAVA" -jar packwiz-installer-bootstrap.jar <ссылка из таблицы>
   ```
4. В игре: настройки графики → рендер Vulkan.

## 5. Цикл разработки
1. В папке `pack/` нужной сборки запускаем `packwiz serve` и держим окно открытым.
2. Меняем моды и конфиги (`packwiz mr add ...` и т. д.), запускаем dev-инстанс — установщик подтягивает изменения.
3. Всё работает — `packwiz refresh`, коммит, push. play-инстанс и друг получат изменения при следующем запуске.

`packwiz serve` обслуживает одну сборку за раз, на порту 8080.

## 6. Проверка датапака shared-lives
В dev-инстансе при создании мира: режим «Выживание», сложность «Сложно» →
«Ещё» → «Наборы данных» → перетащить папку `datapacks\shared-lives`.

## 7. Claude на ПК
- Сессия Claude Code в папке репозитория: читает `CLAUDE.md`, может запускать packwiz, git и Gradle
  (Gradle понадобится для форка Create Fly). Для разработки — самый удобный вариант.
- Или чат в приложении Claude на ПК с подключённой папкой репозитория.

Папка на Mac после переезда устаревает. Если вернёшься к ней — сначала `git pull`.
