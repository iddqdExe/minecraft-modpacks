# Рецепты, которые эпоха 6 убирает (пустышки датапака): вызов recipe_try с ними не удаётся.
# Контроль — рецепт, который должен остаться (сталь в литейной печи), выдаётся.
scoreboard objectives add sbs_test.tmp dummy
function sbs_core_test:recipe_absent {id:"oritech:refinery/rawsheol/iron"}
function sbs_core_test:recipe_absent {id:"oritech:foundry/alloy/netherite"}
function sbs_core_test:recipe_absent {id:"oritech:steel_ingot"}
scoreboard players set #r sbs_test.tmp 0
execute store success score #r sbs_test.tmp run function sbs_core_test:recipe_try {id:"oritech:foundry/alloy/steel"}
execute if score #r sbs_test.tmp matches 1 run tellraw @a "SBS-TEST PASS recipe present oritech:foundry/alloy/steel"
execute unless score #r sbs_test.tmp matches 1 run tellraw @a "SBS-TEST FAIL recipe present oritech:foundry/alloy/steel"
