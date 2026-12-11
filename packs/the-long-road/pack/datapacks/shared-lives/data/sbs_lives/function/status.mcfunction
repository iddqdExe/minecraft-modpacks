# Ответ на /trigger lives — только тому, кто спросил
scoreboard players set @s lives 0
tellraw @s [{text:"Жизней у команды: ",color:"gray"},{score:{name:"#pool",objective:"sbs_lives"},color:"red",bold:true},{text:" из ",color:"gray"},{score:{name:"#max",objective:"sbs_lives"},color:"gray"}]
