# Макрос: творческий мотор в ~dx ~ ~9 крутит вверх жернова в ~dx ~1 ~9, на них сверху падает предмет.
# align xyz: маркер стоит на дробных координатах игрока, без выравнивания предмет падает на угол блока, мимо жерновов.
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~9 create:creative_motor[facing=up]{ScrollValue:256}
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~1 ~9 create:millstone
$execute at @e[type=marker,tag=sbs_test,limit=1] align xyz run summon minecraft:item ~$(dx).5 ~2.2 ~9.5 {Item:{id:"$(item)",count:1},PickupDelay:32767,Motion:[0.0,0.0,0.0]}
