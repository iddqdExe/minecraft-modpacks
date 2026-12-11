# Жизней на команду по умолчанию. Поменять: /function sbs_lives:set {lives:N}
scoreboard players set #max sbs_lives 5
scoreboard players operation #pool sbs_lives = #max sbs_lives
scoreboard players set #over sbs_lives 0
scoreboard players set #init sbs_lives 1
