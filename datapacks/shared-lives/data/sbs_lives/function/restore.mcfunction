# Выбираем напарника до снятия метки, чтобы игрок не телепортировался к себе.
execute if entity @a[tag=!sbs_lives.out,gamemode=!spectator] run tp @s @r[tag=!sbs_lives.out,gamemode=!spectator]
execute unless entity @a[tag=!sbs_lives.out,gamemode=!spectator] run function sbs_lives:to_anchor with storage sbs_lives:gate anchor
tag @s remove sbs_lives.out
function sbs_lives:register
gamemode survival @s
tellraw @a [{selector:"@s",color:"green"},{text:" возвращается в игру. Осталось жизней: ",color:"green"},{score:{name:"#pool",objective:"sbs_lives"},color:"green",bold:true}]
