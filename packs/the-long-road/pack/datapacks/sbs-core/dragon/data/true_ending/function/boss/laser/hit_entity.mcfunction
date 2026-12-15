# True Ending 1.1.4d, limesplatus. Для The Long Road изменён только урон лазера по игроку.
# https://github.com/limesplatus/Vanilla-Refresh/wiki/License (A4, B2, C1)
playsound minecraft:entity.blaze.death hostile @a[distance=..64] ~ ~ ~ 2 .6
playsound minecraft:item.trident.thunder hostile @a[distance=..64] ~ ~ ~ 2 2

particle explosion ~ ~1 ~ 0 0 0 0 1 force @a[distance=..128]

particle end_rod ~ ~1 ~ 0 0 0 1 30 force @a[distance=..128]
particle end_rod ~ ~1 ~ 0 0 0 .5 30 force @a[distance=..128]
particle end_rod ~ ~1 ~ 0 0 0 .25 30 force @a[distance=..128]
particle flash{color:[1.000,1.000,1.000,1.00]} ~ ~1 ~ 0 0 0 .25 6 force @a[distance=..128]

particle dragon_breath ~ ~1 ~ 0 0 0 .3 10 normal

execute unless entity @s[type=player] run return run damage @s 24 true_ending:mob_attack_pierce_shield by @e[sort=nearest,limit=1,type=ender_dragon]
# После победы CombatGear добавляет до 4 × 18%. Компенсируем для цели без брони (16 / 1,72 с округлением float).
execute if dimension minecraft:the_end if score #dragon sbs_core.era matches 1 if predicate sbs_core:era_8/enabled run return run damage @s 9.302324 true_ending:mob_attack_pierce_shield by @e[sort=nearest,limit=1,type=ender_dragon]
damage @s 16 true_ending:mob_attack_pierce_shield by @e[sort=nearest,limit=1,type=ender_dragon]
