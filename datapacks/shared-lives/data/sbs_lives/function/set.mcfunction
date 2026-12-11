# /function sbs_lives:set {lives:N} — задать размер пула и заполнить его. Удобно в начале забега.
$scoreboard players set #max sbs_lives $(lives)
$scoreboard players set #pool sbs_lives $(lives)
tellraw @a [{text:"Пул жизней команды: ",color:"gray"},{score:{name:"#pool",objective:"sbs_lives"},color:"red",bold:true}]
