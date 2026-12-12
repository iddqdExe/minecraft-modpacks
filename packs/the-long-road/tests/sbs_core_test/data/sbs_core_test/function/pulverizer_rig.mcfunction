# Макрос (dx, item): измельчитель в ~dx ~2 ~3 с миллионом энергии и одним предметом на входе.
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~2 ~3 minecraft:air
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~2 ~3 oritech:pulverizer
$execute at @e[type=marker,tag=sbs_test,limit=1] run data merge block ~$(dx) ~2 ~3 {energy:1000000L,capacity:1000000L,items:[{id:"$(item)",count:1},{},{}]}
