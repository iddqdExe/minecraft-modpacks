#!/usr/bin/env bash
# Копирует общие датапаки из datapacks/ в сборки и обновляет индекс packwiz.
# Какие датапаки нужны сборке — в packs/<сборка>/datapacks.txt, по одному имени на строку (# — комментарий).
# Источник правды — datapacks/<имя>. Копия в packs/<сборка>/pack/datapacks/<имя> перезаписывается целиком.
# Запуск из корня репозитория: bash tools/sync-datapacks.sh
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"

for list in "$root"/packs/*/datapacks.txt; do
  [ -e "$list" ] || continue
  pack_name="$(basename "$(dirname "$list")")"
  pack_dir="$(dirname "$list")/pack"

  while IFS= read -r line || [ -n "$line" ]; do
    name="${line%%#*}"
    name="$(printf '%s' "$name" | tr -d '[:space:]')"
    [ -z "$name" ] && continue

    src="$root/datapacks/$name"
    dst="$pack_dir/datapacks/$name"
    if [ ! -f "$src/pack.mcmeta" ]; then
      echo "Нет датапака: $src" >&2
      exit 1
    fi

    rm -rf "${dst:?}"
    mkdir -p "$dst"
    cp -R "$src/." "$dst/"
    # документация в сборку не уезжает
    find "$dst" -name '*.md' -type f -delete
    echo "$name → $pack_name"
  done < "$list"

  (cd "$pack_dir" && packwiz refresh)
done
