# Макрос: ставит блок в ~dx ~ ~12 от маркера, ломает его с выпадением добычи и опыта и сразу ищет сферы опыта рядом.
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~12 $(block)
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~12 minecraft:air destroy
$execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~$(dx).5 ~0.5 ~12.5 $(want) entity @e[type=experience_orb,distance=..1.5] run tellraw @a "SBS-TEST PASS $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~$(dx).5 ~0.5 ~12.5 $(other) entity @e[type=experience_orb,distance=..1.5] run tellraw @a "SBS-TEST FAIL $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] positioned ~$(dx).5 ~0.5 ~12.5 run kill @e[type=item,distance=..1.5]
