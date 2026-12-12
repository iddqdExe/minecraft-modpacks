# Макрос: печь $(block) в ~$(dx) ~ ~2 от маркера, во входе $(input), в топливе уголь.
# Ignited:1b — печь уже разожжена: с Ignity неразожжённая печь не горит.
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~2 $(block){Ignited:1b,Items:[{Slot:0b,id:"$(input)",count:1},{Slot:1b,id:"minecraft:coal",count:1}]}
