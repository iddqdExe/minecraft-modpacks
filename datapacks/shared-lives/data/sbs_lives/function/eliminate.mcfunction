execute if entity @s[tag=sbs_lives.counted] run scoreboard players remove #alive sbs_lives 1
tag @s remove sbs_lives.counted
tag @s add sbs_lives.out
scoreboard players operation @s sbs_lives = #refill sbs_lives
gamemode spectator @s
tellraw @a [{selector:"@s",color:"dark_red",bold:true},{text:" выбывает: общие жизни закончились.",color:"dark_red"}]
title @s subtitle {text:"Дальше — только наблюдать",color:"gray"}
title @s title {text:"Жизни закончились",color:"dark_red"}
