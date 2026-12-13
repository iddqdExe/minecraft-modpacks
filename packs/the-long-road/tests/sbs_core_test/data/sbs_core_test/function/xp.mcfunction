# Руды не дают опыта. Спавнер даёт опыт и служит контролем команды setblock … destroy.
execute at @e[type=marker,tag=sbs_test,limit=1] run kill @e[type=experience_orb,distance=..24]
function sbs_core_test:xp_break {dx:11,block:"minecraft:spawner",want:"if",other:"unless",name:"xp spawner drops xp"}
function sbs_core_test:xp_break {dx:2,block:"minecraft:emerald_ore",want:"unless",other:"if",name:"xp emerald_ore no xp"}
function sbs_core_test:xp_break {dx:5,block:"minecraft:diamond_ore",want:"unless",other:"if",name:"xp diamond_ore no xp"}
function sbs_core_test:xp_break {dx:8,block:"minecraft:deepslate_diamond_ore",want:"unless",other:"if",name:"xp deepslate_diamond_ore no xp"}
execute at @e[type=marker,tag=sbs_test,limit=1] run kill @e[type=experience_orb,distance=..24]
