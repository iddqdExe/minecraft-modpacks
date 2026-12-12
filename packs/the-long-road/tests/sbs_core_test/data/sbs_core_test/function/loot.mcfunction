# Добыча: сундуки в ~X ~ ~5 от маркера получают лут командой loot и проверяются сразу.
# Железный голем роняет чугун, а не железо.
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~0 ~ ~5 minecraft:chest
execute at @e[type=marker,tag=sbs_test,limit=1] run summon minecraft:iron_golem ~0 ~ ~8 {NoAI:1b,Silent:1b,Tags:["sbs_test_golem"]}
execute at @e[type=marker,tag=sbs_test,limit=1] run loot replace block ~0 ~ ~5 container.0 kill @e[type=minecraft:iron_golem,tag=sbs_test_golem,limit=1]
tp @e[type=minecraft:iron_golem,tag=sbs_test_golem] ~ -128 ~
kill @e[type=minecraft:iron_golem,tag=sbs_test_golem]
execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~0 ~ ~5 container.* primity:cast_iron_ingot run tellraw @a "SBS-TEST PASS golem cast iron"
execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~0 ~ ~5 container.* primity:cast_iron_ingot run tellraw @a "SBS-TEST FAIL golem cast iron"
execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~0 ~ ~5 container.* minecraft:iron_ingot run tellraw @a "SBS-TEST PASS golem no iron"
execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~0 ~ ~5 container.* minecraft:iron_ingot run tellraw @a "SBS-TEST FAIL golem no iron"
