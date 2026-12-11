# /function sbs_lives:add — +1 жизнь в пул (например, награда за эпоху)
scoreboard players add #pool sbs_lives 1
execute if score #pool sbs_lives > #max sbs_lives run scoreboard players operation #max sbs_lives = #pool sbs_lives
function sbs_lives:update_bar
tellraw @a [{text:"+1 жизнь команде. Сейчас: ",color:"green"},{score:{name:"#pool",objective:"sbs_lives"},color:"green",bold:true}]
