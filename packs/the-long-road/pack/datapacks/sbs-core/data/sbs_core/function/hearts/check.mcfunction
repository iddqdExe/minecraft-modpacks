# Сердца = 3 + уровень / 5, не больше 10 (как в MITE). Считаем по текущему уровню.
# Нужный модификатор = (min(уровень / 5, 7) − 7) × 2: от −14 (3 сердца) до 0 (10 сердец)
execute store result score @s sbs_core.level run xp query @s levels
scoreboard players operation @s sbs_core.hp = @s sbs_core.level
scoreboard players operation @s sbs_core.hp /= #5 sbs_core.const
execute if score @s sbs_core.hp matches 8.. run scoreboard players set @s sbs_core.hp 7
scoreboard players remove @s sbs_core.hp 7
scoreboard players operation @s sbs_core.hp *= #2 sbs_core.const
# Текущий модификатор. Если его нет (новый игрок, возрождение), команда не срабатывает и записывается 0
execute store result score @s sbs_core.hp_cur run attribute @s minecraft:max_health modifier value get sbs_core:level_hearts
execute unless score @s sbs_core.hp_cur = @s sbs_core.hp run function sbs_core:hearts/apply
