# Маркер логова Stellarity. Генерацию фонтана, врат и повторный призыв ведёт игра.
execute unless score #stellarity.config stellarity.config.enable_ender_dragon matches 0 run function sbs_core:dragon/load
execute unless entity @s[tag=stellarity.post_gen.initialized] if loaded 50 76 -39 run function stellarity:post_gen/initialize

# Связать награды с реальным боем. Состояние маркера переживает /reload и сохранение мира.
execute unless entity @s[tag=sbs_core.fighting] if entity @e[type=ender_dragon,tag=trueEnding_dragon_particlechecked,tag=!trueEnding_mirrordragon,distance=..256] run function sbs_core:dragon/start
# Маркер центрального кристалла на Y=61, полотно выхода на Y=60. Сверху может быть мост.
execute if entity @s[tag=sbs_core.fighting] unless entity @e[type=ender_dragon,distance=..256] if block ~1 ~-1 ~1 end_portal run function sbs_core:dragon/victory
