scoreboard players set #dragon sbs_core.era 1
tag @s remove sbs_core.fighting
scoreboard players add @s stellarity.dragon.times_killed 1
# Запустить авторскую выдачу добычи на одноразовом маркере рядом с фонтаном.
execute positioned 5.5 63 0.5 summon marker run function stellarity:entity/dragon/death/finish_as_marker
execute positioned 50 76 -39 as @n[type=marker,tag=stellarity.altar_of_the_accursed,tag=!stellarity.altar_of_the_accursed_activated,distance=..16] at @s run function stellarity:mechanic/altar_of_the_accursed/activate/animation
execute if score @s stellarity.dragon.times_killed matches 2.. run advancement grant @a[distance=..100,advancements={minecraft:end/kill_dragon=true}] only stellarity:dragons_den/god_slayer
advancement grant @a[distance=..100] only minecraft:end/kill_dragon
