tag @s add sbs_core.fighting
# Четыре кристалла понадобятся только со второго боя.
execute if score @s stellarity.dragon.times_killed matches 1.. run advancement grant @a[distance=..100] only stellarity:dragons_den/sacrificial_ritual
execute if score @s stellarity.dragon.times_killed matches 2.. run advancement grant @a[distance=..100] only stellarity:dragons_den/third_times_the_charm
