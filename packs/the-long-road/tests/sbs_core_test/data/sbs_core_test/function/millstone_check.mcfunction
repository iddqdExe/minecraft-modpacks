# Проверка жерновов (по расписанию из run, через 400 тиков): в инвентаре жерновов дроблёная руда.
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~10 ~1 ~9 Inventory[{id:"create:crushed_raw_iron"}] run tellraw @a "SBS-TEST PASS millstone raw_iron -> crushed"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~10 ~1 ~9 Inventory[{id:"create:crushed_raw_iron"}] run tellraw @a "SBS-TEST FAIL millstone raw_iron -> crushed"
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~12 ~1 ~9 Inventory[{id:"create:crushed_raw_gold"}] run tellraw @a "SBS-TEST PASS millstone raw_gold -> crushed"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~12 ~1 ~9 Inventory[{id:"create:crushed_raw_gold"}] run tellraw @a "SBS-TEST FAIL millstone raw_gold -> crushed"
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~14 ~1 ~9 Inventory[{id:"create:crushed_raw_copper"}] run tellraw @a "SBS-TEST PASS millstone raw_copper -> crushed"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~14 ~1 ~9 Inventory[{id:"create:crushed_raw_copper"}] run tellraw @a "SBS-TEST FAIL millstone raw_copper -> crushed"
tellraw @a "SBS-TEST millstone done"
