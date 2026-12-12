# Сердца по уровню: уровень игрока, нужный и текущий модификатор максимума здоровья
scoreboard objectives add sbs_core.level dummy
scoreboard objectives add sbs_core.hp dummy
scoreboard objectives add sbs_core.hp_cur dummy
scoreboard objectives add sbs_core.const dummy
scoreboard players set #2 sbs_core.const 2
scoreboard players set #5 sbs_core.const 5
# Флаг эпохи мира (#world sbs_core.era, ставят врата) и общая команда игроков для командных квестов JustQuests
scoreboard objectives add sbs_core.era dummy
team add sbs_road
schedule function sbs_core:era_7/sync 5s replace
# Дождаться загрузки правил Ок перед первой сверкой книги.
schedule function sbs_core:era_8/watch 1s replace
