# Запуск всех проверок у игрока. Нужен творческий мир с командами и подключённым датапаком sbs-core.
# Итог — строки «SBS-TEST PASS|FAIL <имя>» в чате и в logs/latest.log. Печи проверяются через 15 секунд, бур — через 30.
kill @e[type=marker,tag=sbs_test]
summon minecraft:marker ~ ~ ~ {Tags:["sbs_test"]}
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~ ~-1 ~2 ~15 ~-1 ~12 minecraft:stone
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~ ~ ~2 ~15 ~3 ~12 minecraft:air
function sbs_core_test:furnaces/setup
function sbs_core_test:loot
function sbs_core_test:xp
function sbs_core_test:drill
function sbs_core_test:fan
function sbs_core_test:millstone
function sbs_core_test:era
function sbs_core_test:pulverizer
function sbs_core_test:recipes_absent
schedule function sbs_core_test:furnaces/check 300t
schedule function sbs_core_test:drill_check 600t
schedule function sbs_core_test:millstone_check 400t
schedule function sbs_core_test:pulverizer_check 200t
tellraw @a "SBS-TEST start: печи проверятся через 15 секунд, бур — через 30"
