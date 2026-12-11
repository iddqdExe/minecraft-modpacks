tag @s add sbs_lives.out
gamemode spectator @s
tellraw @a [{selector:"@s",color:"dark_red",bold:true},{text:" выбывает: общие жизни закончились.",color:"dark_red"}]
title @s subtitle {text:"Дальше — только наблюдать",color:"gray"}
title @s title {text:"Жизни закончились",color:"dark_red"}
