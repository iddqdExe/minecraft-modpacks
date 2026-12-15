# Если при следующем входе напарника нет, вернём игрока к месту пополнения.
data modify storage sbs_lives:gate anchor.dimension set from entity @s Dimension
data modify storage sbs_lives:gate anchor.x set from entity @s Pos[0]
data modify storage sbs_lives:gate anchor.y set from entity @s Pos[1]
data modify storage sbs_lives:gate anchor.z set from entity @s Pos[2]
