scoreboard players set @s sbs_lives.deaths 0
# Смерть уже выбывшего не считается
execute if entity @s[tag=sbs_lives.out] run return 0
scoreboard players remove #pool sbs_lives 1
execute if score #pool sbs_lives matches ..0 run scoreboard players set #pool sbs_lives 0
function sbs_lives:update_bar
# Жизни ещё есть — обычное возрождение
execute if score #pool sbs_lives matches 1.. run tellraw @a [{selector:"@s",color:"gold"},{text:" погибает. Осталось жизней: ",color:"red"},{score:{name:"#pool",objective:"sbs_lives"},color:"red",bold:true}]
# Это была последняя жизнь — игрок выбывает
execute if score #pool sbs_lives matches 0 run function sbs_lives:eliminate
