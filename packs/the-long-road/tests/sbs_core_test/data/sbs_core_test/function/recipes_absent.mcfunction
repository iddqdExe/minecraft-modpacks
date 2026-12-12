# Рецепт стали в верстаке эпоха 6 убирает пустышкой: вызов recipe_try с ним не удаётся.
# Контроль — крафтовый рецепт, который должен остаться (мотор Oritech), выдаётся. Рецепты машин Oritech
# (нефтезавод, литейная печь) в книгу рецептов не попадают и через recipe give не проверяются — их проверяют
# era6.test.mjs и check-datapack.
scoreboard objectives add sbs_test.tmp dummy
function sbs_core_test:recipe_absent {id:"oritech:steel_ingot"}
scoreboard players set #r sbs_test.tmp 0
execute store success score #r sbs_test.tmp run function sbs_core_test:recipe_try {id:"oritech:motor"}
execute if score #r sbs_test.tmp matches 1 run tellraw @a "SBS-TEST PASS recipe present oritech:motor"
execute unless score #r sbs_test.tmp matches 1 run tellraw @a "SBS-TEST FAIL recipe present oritech:motor"
