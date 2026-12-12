# Бур Create в работе: творческий мотор крутит механический бур, перед буром — обсидиан или камень.
# Мотор на 256 об/мин: без правила бур ломает обсидиан примерно за 10 секунд. Проверка — drill_check через 600 тиков.
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~0 ~ ~10 create:creative_motor[facing=east]{ScrollValue:256}
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~1 ~ ~10 create:mechanical_drill[facing=east]
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~2 ~ ~10 minecraft:obsidian
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~5 ~ ~10 create:creative_motor[facing=east]{ScrollValue:256}
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~6 ~ ~10 create:mechanical_drill[facing=east]
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~7 ~ ~10 minecraft:stone
