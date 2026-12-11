# /execute as <игрок> run function sbs_lives:revive — вернуть выбывшего за 1 жизнь из пула
execute unless entity @s[tag=sbs_lives.out] run return run tellraw @a {text:"Этот игрок не выбывал.",color:"gray"}
execute unless score #pool sbs_lives matches 1.. run return run tellraw @a {text:"В пуле нет жизней для возвращения.",color:"gray"}
execute unless entity @a[tag=!sbs_lives.out] run return run tellraw @a {text:"Некому принять игрока: выбыли все.",color:"gray"}
scoreboard players remove #pool sbs_lives 1
tag @s remove sbs_lives.out
tp @s @r[tag=!sbs_lives.out]
gamemode survival @s
function sbs_lives:update_bar
tellraw @a [{selector:"@s",color:"green"},{text:" возвращается в игру. Осталось жизней: ",color:"green"},{score:{name:"#pool",objective:"sbs_lives"},color:"green",bold:true}]
