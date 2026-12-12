# The Long Road · Путеводитель

[Открыть сайт](https://iddqdexe.github.io/minecraft-modpacks/) · [Скачать RC08 и прочитать инструкцию](https://github.com/iddqdExe/minecraft-modpacks/releases/tag/the-long-road-rc08) · [Исходники сборки](https://github.com/iddqdExe/minecraft-modpacks/tree/the-long-road-rc08)

Здесь живёт статический сайт для совместного прохождения The Long Road. GitHub Pages публикует корень ветки `gh-pages`. Сборка и её зависимости распространяются отдельно через GitHub Releases и страницы авторов.

## Запуск

В корне сайта запустите `python -m http.server 8080 --bind 127.0.0.1` и откройте [локальную страницу](http://127.0.0.1:8080/). Файлы загружаются через HTTP. Сборка фронтенда и установка зависимостей не нужны.

## Как это работает

- Десять эпох и 109 заданий соответствуют [RC08](https://github.com/iddqdExe/minecraft-modpacks/tree/the-long-road-rc08/packs/the-long-road/pack/datapacks/sbs-core/data/sbs_core/justquests/quests). В `assets/quests.json` для каждой главы хранится массив троек из идентификатора, названия и подсказки. В основе глав 0–6 лежат квесты WurfilaXDD для Gradual Tech Survival, адаптированные с согласия автора.
- Книга записывает отмеченные задания в localStorage текущего браузера. Отметки не меняют мир Minecraft. Параметр `eyes` в ссылке и QR-коде содержит только выбранные испытания. Открытка рисуется локально в браузере.
- Четыре звуковых пейзажа синтезирует Web Audio по нажатию на кнопку звука. Панорамы и сцены эпох созданы с помощью генеративной графики как иллюстрации для сайта. Внешний вид мира в игре зависит от генерации, ресурсов и шейдеров.
- Шрифты Golos Text, Russo One и Press Start 2P загружаются локально. Лицензии SIL OFL лежат в `assets/`. Для QR-кода используется [qrcode-generator 2.0.4](https://github.com/kazuhikoarase/qrcode-generator) Казухико Арасэ, лицензия MIT в `vendor/LICENSE.txt`.

При обновлении версии проверьте тексты и ссылки в `index.html`, порядок и условия эпох в `app.js`, соответствие заданий файлу `assets/quests.json` и совместимость ссылок на испытания. Проверьте скачивание открытки и переход по её коду на опубликованной странице.

Неофициальная сборка для Minecraft. Проект не связан с Mojang или Microsoft.
