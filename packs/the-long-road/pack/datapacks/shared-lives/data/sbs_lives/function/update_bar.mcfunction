execute store result bossbar sbs_lives:pool max run scoreboard players get #max sbs_lives
execute store result bossbar sbs_lives:pool value run scoreboard players get #pool sbs_lives
bossbar set sbs_lives:pool name [{text:"Жизни команды: "},{score:{name:"#pool",objective:"sbs_lives"}},{text:" / "},{score:{name:"#max",objective:"sbs_lives"}}]
