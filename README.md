# minecraft-modpacks — хаб сборок Minecraft

Здесь живут все наши сборки. Каждая лежит в своей папке в `packs/`, общие правила и знания — на уровне хаба.

- [PROJECT.md](PROJECT.md) — паспорт хаба: формат, базовая платформа, правила, журнал решений
- [docs/vulkan-compat.md](docs/vulkan-compat.md) — что работает и что ломается на Vulkan-рендерере
- [docs/dev-setup.md](docs/dev-setup.md) — рабочее место на игровом ПК: программы, стенд, инстансы, цикл разработки
- [ports/README.md](ports/README.md) — реестр модов, которые портируем сами
- [datapacks/](datapacks/) — общие датапаки: [shared-lives](datapacks/shared-lives/) — общий пул жизней на команду
- [CLAUDE.md](CLAUDE.md) — правила для сессий Claude Code
- [packs/_template/](packs/_template/) — шаблон новой сборки

## Сборки

| Папка | Идея | Статус |
|---|---|---|
| [packs/_base](packs/_base/) | Фундамент: производительность, шейдеры, дальность прорисовки, мир без новых мобов, анимации, удобства — есть в каждой сборке | проверен на стенде |
| [packs/step-by-step](packs/step-by-step/) | Step By Step: длинная прогрессия в духе Better Than Wolves и MITE | подбор модов |

## Как подключить сборку к инстансу (Modrinth App)

> Репозиторий приватный, поэтому ссылка на raw.githubusercontent.com ниже сейчас отдаёт 404. Пока работает только
> dev-инстанс через `packwiz serve`. Способ раздачи сборки другу — открытый вопрос в [PROJECT.md](PROJECT.md).

1. Создай инстанс: «+» → Create instance → Custom setup, загрузчик Fabric, версии Minecraft и Fabric Loader —
   как в `packs/<сборка>/pack/pack.toml` (версия загрузчика — в Loader version → Other). Загрузчик packwiz сам не ставит.
2. Скачай `packwiz-installer-bootstrap.jar` со страницы https://github.com/packwiz/packwiz-installer-bootstrap/releases
   и положи в папку инстанса: `%APPDATA%\ModrinthApp\profiles\<инстанс>\`.
3. Инстанс → Settings → Launch hooks → Customize → Pre-launch (кавычки вокруг `$INST_JAVA` обязательны):
   ```
   "$INST_JAVA" -jar packwiz-installer-bootstrap.jar https://raw.githubusercontent.com/iddqdExe/minecraft-modpacks/main/packs/<сборка>/pack/pack.toml
   ```
4. Запускай: перед каждым стартом моды и конфиги синхронизируются с репозиторием. В новом инстансе игра сразу
   стартует на Vulkan. Если Aetherium всё же предложит переключиться на Vulkan — соглашайся и запусти игру ещё раз.
5. Моды не обновляй и не удаляй через Modrinth App: составом управляет packwiz.

Файлы с CurseForge, у которых автор запретил стороннюю загрузку, установщик попросит скачать вручную.
В Prism Launcher схема та же: команда — в Settings → Custom commands → Pre-launch command, jar — в папку `minecraft` инстанса.

Для разработки вместо ссылки на GitHub используем `http://localhost:8080/pack.toml` и `packwiz serve` — см. [docs/dev-setup.md](docs/dev-setup.md).
