# Как завести packwiz-часть новой сборки

Этот файл в новую сборку не копируем: в папке `pack/` всё попадает в индекс и уезжает в инстанс.

```
cp -R packs/_template packs/<папка> && rm packs/<папка>/pack/HOWTO.md
cd packs/<папка>/pack
packwiz init --name "<Название>" --mc-version 26.3 --modloader fabric --fabric-version <версия>
packwiz mr add fabric-api
packwiz mr add sodium
packwiz cf add aetherium-vulkan-shader-mod
```

Экспорт: `packwiz mr export` (Modrinth, основной), `packwiz cf export` (CurseForge, при необходимости).
Свои порты: `packwiz url add <имя> <ссылка на jar в GitHub Releases>`.
