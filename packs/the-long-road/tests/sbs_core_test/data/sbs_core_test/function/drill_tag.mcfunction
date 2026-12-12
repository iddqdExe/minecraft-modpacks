# Макрос: блок $(block) в ~$(dx) ~ ~3 от маркера — в теге create:non_breakable ($(want) = if) или нет ($(want) = unless).
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~3 $(block)
$execute at @e[type=marker,tag=sbs_test,limit=1] $(want) block ~$(dx) ~ ~3 #create:non_breakable run tellraw @a "SBS-TEST PASS $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] $(other) block ~$(dx) ~ ~3 #create:non_breakable run tellraw @a "SBS-TEST FAIL $(name)"
