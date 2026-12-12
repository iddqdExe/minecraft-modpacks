# Флаг эпохи: open_N только поднимает #world sbs_core.era и не опускает его; исходное значение мира восстанавливается.
# Команда: игрок без команды через тик попадает в sbs_road (проверка — era_team_check через 2 тика).
scoreboard objectives add sbs_test.tmp dummy
scoreboard players set #saved sbs_test.tmp -1
execute store result score #saved sbs_test.tmp run scoreboard players get #world sbs_core.era
scoreboard players set #world sbs_core.era 0
function sbs_core:era/open_1
function sbs_core_test:era_get
execute if score #got sbs_test.tmp matches 1 run tellraw @a "SBS-TEST PASS era open_1"
execute unless score #got sbs_test.tmp matches 1 run tellraw @a "SBS-TEST FAIL era open_1"
function sbs_core:era/open_1
function sbs_core_test:era_get
execute if score #got sbs_test.tmp matches 1 run tellraw @a "SBS-TEST PASS era idempotent"
execute unless score #got sbs_test.tmp matches 1 run tellraw @a "SBS-TEST FAIL era idempotent"
function sbs_core:era/open_3
function sbs_core:era/open_2
function sbs_core_test:era_get
execute if score #got sbs_test.tmp matches 3 run tellraw @a "SBS-TEST PASS era no downgrade"
execute unless score #got sbs_test.tmp matches 3 run tellraw @a "SBS-TEST FAIL era no downgrade"
function sbs_core:era/open_7
function sbs_core_test:era_get
execute if score #got sbs_test.tmp matches 7 run tellraw @a "SBS-TEST PASS era open_7"
execute unless score #got sbs_test.tmp matches 7 run tellraw @a "SBS-TEST FAIL era open_7"
execute if score #saved sbs_test.tmp matches 0.. run scoreboard players operation #world sbs_core.era = #saved sbs_test.tmp
execute if score #saved sbs_test.tmp matches ..-1 run scoreboard players reset #world sbs_core.era
team leave @s
tag @s add sbs_test_era
schedule function sbs_core_test:era_team_check 2t
