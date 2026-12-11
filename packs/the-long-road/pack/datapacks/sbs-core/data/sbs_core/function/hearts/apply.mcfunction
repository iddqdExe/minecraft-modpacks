# Модификатор с тем же именем второй раз не добавить — сначала убираем старый.
# Лишнее здоровье при снижении максимума игра срезает сама
attribute @s minecraft:max_health modifier remove sbs_core:level_hearts
execute store result storage sbs_core:hearts value int 1 run scoreboard players get @s sbs_core.hp
function sbs_core:hearts/set with storage sbs_core:hearts
