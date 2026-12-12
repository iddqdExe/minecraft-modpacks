# Запуск всех проверок у игрока. Нужен творческий мир с командами и подключённым датапаком sbs-core.
# Итог — строки «SBS-TEST PASS|FAIL <имя>» в чате и в logs/latest.log. Печи проверяются через 15 секунд.
kill @e[type=marker,tag=sbs_test]
summon minecraft:marker ~ ~ ~ {Tags:["sbs_test"]}
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~ ~-1 ~2 ~15 ~-1 ~8 minecraft:stone
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~ ~ ~2 ~15 ~3 ~8 minecraft:air
function sbs_core_test:furnaces/setup
function sbs_core_test:loot
schedule function sbs_core_test:furnaces/check 300t
tellraw @a "SBS-TEST start: печи проверятся через 15 секунд"
