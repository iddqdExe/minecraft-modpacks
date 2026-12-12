# Жернова Create (андезитовая часть, эпоха 4) мелют сырое железо и золото в дроблёную руду 1:1 — рецепты датапака
# sbs-core. Сырую медь не мелют. Мотор снизу крутит жернова, предмет падает на них сверху и сам уходит внутрь.
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~10 ~ ~9 ~14 ~3 ~9 minecraft:air
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~12 ~1 ~9 run kill @e[type=item,distance=..4]
function sbs_core_test:millstone_rig {dx:10,item:"minecraft:raw_iron"}
function sbs_core_test:millstone_rig {dx:12,item:"minecraft:raw_gold"}
function sbs_core_test:millstone_rig {dx:14,item:"minecraft:raw_copper"}
