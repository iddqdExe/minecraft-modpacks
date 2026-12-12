# Проверка измельчителя (по расписанию из run, через 200 тиков): руды ×2 эпохи 6 в выходном слоте.
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~2 ~2 ~3 items[{id:"oritech:iron_dust",count:2}] run tellraw @a "SBS-TEST PASS pulverizer raw_iron -> 2 dust"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~2 ~2 ~3 items[{id:"oritech:iron_dust",count:2}] run tellraw @a "SBS-TEST FAIL pulverizer raw_iron -> 2 dust"
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~4 ~2 ~3 items[{id:"sbs_core:diamond_dust",count:4}] run tellraw @a "SBS-TEST PASS pulverizer diamond_ore -> 4 dust"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~4 ~2 ~3 items[{id:"sbs_core:diamond_dust",count:4}] run tellraw @a "SBS-TEST FAIL pulverizer diamond_ore -> 4 dust"
execute at @e[type=marker,tag=sbs_test,limit=1] if data block ~6 ~2 ~3 items[{id:"minecraft:netherite_scrap",count:2}] run tellraw @a "SBS-TEST PASS pulverizer ancient_debris -> 2 scrap"
execute at @e[type=marker,tag=sbs_test,limit=1] unless data block ~6 ~2 ~3 items[{id:"minecraft:netherite_scrap",count:2}] run tellraw @a "SBS-TEST FAIL pulverizer ancient_debris -> 2 scrap"
tellraw @a "SBS-TEST pulverizer done"
