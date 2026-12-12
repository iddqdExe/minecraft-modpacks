# Макрос: печь $(block) в ~$(dx) ~ ~2 от маркера, во входе $(input), в топливе уголь.
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~2 $(block){Items:[{Slot:0b,id:"$(input)",count:1},{Slot:1b,id:"minecraft:coal",count:1}]}
