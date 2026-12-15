# После конца игры вошедший позже тоже только наблюдает
execute if score #over sbs_lives matches 1 run tag @a[tag=!sbs_lives.out] add sbs_lives.out
# Учитываем живых при первом входе. При выходе из мира счёт не меняется.
execute as @a[tag=!sbs_lives.out,tag=!sbs_lives.counted] run function sbs_lives:register
# Обрабатываем каждую смерть
execute as @a[scores={sbs_lives.deaths=1..}] run function sbs_lives:on_death
# В том числе выбывшие до обновления, у которых пока нет личного счёта.
execute if score #over sbs_lives matches 0 if score #refill sbs_lives matches 1.. as @a[tag=sbs_lives.out] unless score @s sbs_lives >= #refill sbs_lives run function sbs_lives:restore
# Выбывшие остаются наблюдателями, даже если кто-то сменит им режим
gamemode spectator @a[tag=sbs_lives.out,gamemode=!spectator]
# До первого входа #alive ещё нет. Выбывание последнего участника обнулит счёт.
execute if score #over sbs_lives matches 0 if score #alive sbs_lives matches 0 run function sbs_lives:game_over
# /trigger lives: ответить и снова разрешить команду (trigger выключается после каждого использования)
execute as @a[scores={lives=1..}] run function sbs_lives:status
scoreboard players enable @a lives
