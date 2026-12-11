# Обрабатываем каждую смерть
execute as @a[scores={sbs_lives.deaths=1..}] run function sbs_lives:on_death
# Выбывшие остаются наблюдателями, даже если кто-то сменит им режим
gamemode spectator @a[tag=sbs_lives.out,gamemode=!spectator]
# После конца игры вошедший позже тоже только наблюдает
execute if score #over sbs_lives matches 1 run tag @a[tag=!sbs_lives.out] add sbs_lives.out
# Все выбыли — конец игры
execute if score #over sbs_lives matches 0 if entity @a unless entity @a[tag=!sbs_lives.out] run function sbs_lives:game_over
# /trigger lives: ответить и снова разрешить команду (trigger выключается после каждого использования)
execute as @a[scores={lives=1..}] run function sbs_lives:status
scoreboard players enable @a lives
