# Макрос (id): PASS, если рецепта с таким ид в игре нет.
scoreboard players set #r sbs_test.tmp 0
$execute store success score #r sbs_test.tmp run function sbs_core_test:recipe_try {id:"$(id)"}
$execute if score #r sbs_test.tmp matches 0 run tellraw @a "SBS-TEST PASS recipe absent $(id)"
$execute unless score #r sbs_test.tmp matches 0 run tellraw @a "SBS-TEST FAIL recipe absent $(id)"
