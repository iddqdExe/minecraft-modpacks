# Награда за первые врата эпохи. Номер пополнения сохраняется между входами.
execute if score #over sbs_lives matches 1 run return 0
scoreboard players operation #pool sbs_lives = #max sbs_lives
scoreboard players add #refill sbs_lives 1
execute as @r[tag=!sbs_lives.out,gamemode=!spectator] run function sbs_lives:remember_anchor
tellraw @a [{text:"Эпоха пройдена! Общие жизни восстановлены: ",color:"green"},{score:{name:"#pool",objective:"sbs_lives"},color:"green",bold:true}]
execute as @a[tag=sbs_lives.out] run function sbs_lives:restore
