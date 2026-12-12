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
# Алмазная руда всегда падает блоком — с Удачей, шёлковым касанием и без чар.
function sbs_core_test:loot_mine {dx:1,block:"minecraft:diamond_ore",tool:"minecraft:diamond_pickaxe[minecraft:enchantments={\"minecraft:fortune\":3}]",keep:"minecraft:diamond_ore",drop:"minecraft:diamond",name:"loot diamond_ore fortune"}
function sbs_core_test:loot_mine {dx:2,block:"minecraft:diamond_ore",tool:"minecraft:diamond_pickaxe[minecraft:enchantments={\"minecraft:silk_touch\":1}]",keep:"minecraft:diamond_ore",drop:"minecraft:diamond",name:"loot diamond_ore silk"}
function sbs_core_test:loot_mine {dx:3,block:"minecraft:diamond_ore",tool:"minecraft:diamond_pickaxe",keep:"minecraft:diamond_ore",drop:"minecraft:diamond",name:"loot diamond_ore plain"}
function sbs_core_test:loot_mine {dx:4,block:"minecraft:deepslate_diamond_ore",tool:"minecraft:diamond_pickaxe",keep:"minecraft:deepslate_diamond_ore",drop:"minecraft:diamond",name:"loot deepslate_diamond_ore plain"}
# Предмет алмазной пыли зарегистрирован модом sbs-core 0.3.0.
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~5 ~ ~5 minecraft:chest
execute at @e[type=marker,tag=sbs_test,limit=1] run item replace block ~5 ~ ~5 container.0 with sbs_core:diamond_dust
execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~5 ~ ~5 container.0 sbs_core:diamond_dust run tellraw @a "SBS-TEST PASS dust item"
execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~5 ~ ~5 container.0 sbs_core:diamond_dust run tellraw @a "SBS-TEST FAIL dust item"
# Бур Create не ломает блоки, которые не берёт железная кирка (тег create:non_breakable).
function sbs_core_test:drill_tag {dx:12,block:"minecraft:obsidian",want:"if",other:"unless",name:"drill tag obsidian"}
function sbs_core_test:drill_tag {dx:13,block:"minecraft:ancient_debris",want:"if",other:"unless",name:"drill tag ancient_debris"}
function sbs_core_test:drill_tag {dx:14,block:"minecraft:stone",want:"unless",other:"if",name:"drill tag stone"}
function sbs_core_test:drill_tag {dx:15,block:"minecraft:iron_ore",want:"unless",other:"if",name:"drill tag iron_ore"}
