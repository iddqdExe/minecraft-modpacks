# Текущая эпоха мира в #got sbs_test.tmp; -1 (или 0), если табло нет или счёт не задан.
scoreboard players set #got sbs_test.tmp -1
execute store result score #got sbs_test.tmp run scoreboard players get #world sbs_core.era
