# Проверка бура и вентилятора (по расписанию из run, через 600 тиков): обсидиан цел, камень сломан, железо стало чугуном,
# алмазная руда и пыль не сгорели.
execute at @e[type=marker,tag=sbs_test,limit=1] if block ~2 ~ ~10 minecraft:obsidian run tellraw @a "SBS-TEST PASS drill keeps obsidian"
execute at @e[type=marker,tag=sbs_test,limit=1] unless block ~2 ~ ~10 minecraft:obsidian run tellraw @a "SBS-TEST FAIL drill keeps obsidian"
execute at @e[type=marker,tag=sbs_test,limit=1] if block ~7 ~ ~10 minecraft:air run tellraw @a "SBS-TEST PASS drill breaks stone"
execute at @e[type=marker,tag=sbs_test,limit=1] unless block ~7 ~ ~10 minecraft:air run tellraw @a "SBS-TEST FAIL drill breaks stone"
# Вентилятор: предмет у стенки стал чугуном (а не железом и не остался дроблёной рудой).
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 if entity @e[type=item,distance=..3,nbt={Item:{id:"primity:cast_iron_ingot"}}] run tellraw @a "SBS-TEST PASS fan crushed_raw_iron -> cast iron"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 unless entity @e[type=item,distance=..3,nbt={Item:{id:"primity:cast_iron_ingot"}}] run tellraw @a "SBS-TEST FAIL fan crushed_raw_iron -> cast iron"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 if entity @e[type=item,distance=..3,nbt={Item:{id:"minecraft:iron_ingot"}}] run tellraw @a "SBS-TEST FAIL fan gives iron"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 if entity @e[type=item,distance=..3,nbt={Item:{id:"minecraft:diamond_ore"}}] run tellraw @a "SBS-TEST PASS fan keeps diamond_ore"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 unless entity @e[type=item,distance=..3,nbt={Item:{id:"minecraft:diamond_ore"}}] run tellraw @a "SBS-TEST FAIL fan keeps diamond_ore"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 if entity @e[type=item,distance=..3,nbt={Item:{id:"sbs_core:diamond_dust"}}] run tellraw @a "SBS-TEST PASS fan keeps diamond_dust"
execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~8.5 ~ ~14.5 unless entity @e[type=item,distance=..3,nbt={Item:{id:"sbs_core:diamond_dust"}}] run tellraw @a "SBS-TEST FAIL fan keeps diamond_dust"
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~2 ~ ~14 minecraft:air
tellraw @a "SBS-TEST drill done"
