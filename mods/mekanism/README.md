# Mekanism для Fabric 26.3 · металлургический наполнитель

Промежуточный порт для проверки первой машины. Версия `10.8.0-alpha+fabric.infuser.1`.
Основа — [Mekanism 10.8.0 alpha, NeoForge 26.3.0.119](https://github.com/mekanism/Mekanism/tree/376915142d5d18596127dcb0a3e1f656e1b26e17).
Сохранены [лицензия MIT](upstream/LICENSE), [авторство и благодарности](upstream/README.md).
Это отдельная реализация на Fabric. Совместимость с мирами NeoForge и двоичным API оригинала не заявлена.

## Сборка и проверки

Из `mods/mekanism` с JDK 25 в `JAVA_HOME` и Node.js 22. Для запуска мода нужны Fabric Loader 0.20.1,
Fabric API 0.169.0+26.3 и Forge Config API Port 26.3.1. Team Reborn Energy 5.0.0 вложена в jar.
Конфиг расхода на сервере — `mekanism-usage.toml`, ключ `metallurgicInfuser`.

```powershell
node tools/verify-upstream.mjs
.\gradlew.bat test jar verifyInfuserJar
.\gradlew.bat build --dry-run
.\gradlew.bat build
.\gradlew.bat runGameTest -Pcheckpoint=save
.\gradlew.bat runGameTest -Pcheckpoint=resume
```

- Первые две строки работают без запуска Minecraft. Задача `verifyInfuserJar` проверяет набор файлов,
  SHA-256 ресурсов, отсутствие прямых ссылок на OpenGL и клиентские классы из общего кода.
- `build` включает только серверные GameTest без окна. При первом запуске задача `prepareGameTestMods`
  получает Powah 26.3.0-alpha+fabric.1 и Cloth Config 26.3.161 в `build/gametest-libs` с проверкой
  хешей из The Long Road. Обе зависимости используются только на тестовом сервере.
  С готовым кешем работает `--offline`.
- Рабочая папка сервера — `build/gametest/server`. Основной прогон восстанавливает блок из NBT в памяти.
  Последние две команды проверяют запись и чтение `checkpoints/infuser.nbt` в разных JVM.
  Не очищайте `build` между запусками. Проверяется состояние одной машины на 100-м тике.
  Полное переоткрытие игрового мира остаётся отдельной проверкой.
- Отчёты — `build/test-results/test/*.xml`, `build/gametest/server/reports/{results,save,resume}.xml`.
  Должно быть 16 юнит-тестов и 20 сценариев `mekanism_gametest` в каждом серверном отчёте.
  Ванильный `minecraft:always_pass` считают отдельно. Сборка лежит в `build/libs/`.

## Эталон и ресурсы

В `upstream/` сохранён срез оригинала, вне путей компиляции и загрузки ресурсов.
[files.sha256](upstream/files.sha256) описывает 24 файла среза.
[resources.tsv](upstream/resources.tsv) связывает 316 ресурсов с их ID, путём и хешами до и после переноса.
Для полной сверки с исходниками можно распаковать архив в отдельный каталог под `build`.

```powershell
$sha = '376915142d5d18596127dcb0a3e1f656e1b26e17'
New-Item -ItemType Directory -Force build/reference | Out-Null
curl.exe -fL "https://codeload.github.com/mekanism/Mekanism/zip/$sha" -o build/upstream.zip
Get-FileHash build/upstream.zip
tar.exe -xf build/upstream.zip -C build/reference --strip-components=1 "Mekanism-$sha/src" "Mekanism-$sha/LICENSE" "Mekanism-$sha/README.md" "Mekanism-$sha/gradle.properties"
node tools/verify-upstream.mjs --reference build/reference
```

SHA-256 проверенного архива — `1ff11e46e9497e475b3436d8f3ba4a7e6b9cbf7a0fe53b264cb168385851f4f8`.
При перепаковке GitHub решающими остаются хеши отдельных файлов. Флаг `--write` с `--reference`
пересоздаёт только список ресурсов. Для трёх конверсий проверяются замена `neoforge:or` на
`fabric:any` и повторное применение преобразования. Ещё четыре изменения затрагивают
две локали, тег кирки и перенос состояния через таблицу лута. Остальные 309 файлов совпадают побайтово.

## Проверка машины

У предметов по умолчанию спереди, слева и сверху вход материала, снизу вход реагента, сзади
батарея, справа выход. Стороны задаются относительно фасада. У блока с фасадом на север выход
смотрит на запад. Энергия поступает со всех шести граней. Для химии справа выход, на остальных
гранях вход. Меню по отдельности переключает каналы, грани, автоподачу результата и режим сигнала.

На стенде после допуска к клиенту возьмите `mekanism:metallurgic_infuser` из творческой вкладки
или соберите из четырёх железных слитков, двух печей, двух порций редстоуна и слитка осмия.
Проведите `powah:energy_cable_basic` от `powah:energy_cell_creative`. В левый слот положите
пыль редстоуна, в соседний медный слиток. Через 200 рабочих тиков при 5 FE/тик ожидается
один `mekanism:alloy_infused`. Две пыли и `mekanism:ingot_osmium` дают `mekanism:basic_control_circuit`.
Редстоун в слоте питания даёт по рецепту 10 000 FE целиком. В штатную ёмкость 1 000 FE он не помещается.

| Оригинал | Реализация на Fabric | Проверка | Граница этой версии |
|---|---|---|---|
| `ChemicalResource`, `ChemicalStack`, `IChemicalTank` | `api/chemical`, `ChemicalTank`, `ChemicalStorage` | `ChemicalCodecTest`, `StorageTest`, загрузка 65 ID | Свойство вещества и ссылки текущего мира. Нет полных data maps |
| `IEnergyContainer`, `MachineEnergyContainer` | `EnergyBuffer`, Team Reborn Energy, FE 1 к 1 | Лимит int, запас long, откаты, кабель и батарея Powah | Потребитель без собственных сетей и улучшений |
| `metallurgic_infusing`, `chemical_conversion`, `energy_conversion` | `recipe/`, синхронизация Fabric | 56 рецептов по сети через кодеки и реальные операции | 30 рецептов наполнителя ядра, 19 конверсий реагентов, две энергетические, четыре плавки и крафт |
| `TileEntityMetallurgicInfuser`, `AttachedSideConfig` | `machine/`, компоненты предмета и NBT | `InfuserGameTests`, `InfuserTransferGameTests`, `SideConfigTest` | Хранение прогресса при сохранении блока. При добыче переносятся запасы и настройки |
| `GuiMetallurgicInfuser`, модель CyanideX | `InfuserMenu`, `InfuserScreen`, оригинальная модель | `InfuserMenuTest`, `InfuserResourcesTest`, сервер с тестовым игроком | Минимальный интерфейс RU/EN. Внешний вид и игра вдвоём требуют стенда |

В этом срезе нет генерации осмия, полной цепочки сырья, других машин, модулей Generators,
Tools и Additions, интеграции JEI или изменений сборки. Часть входов доступна через творчество.
Для визуальной проверки нужны вращение модели и предмет в руке, шкалы, клики и подсказки на
обоих языках, смена ресурсов, подключение второго игрока и повторная загрузка мира.
Проверка Vulkan с Sodium и Aetherium пока не проводилась.
