# Core RPG проверяет личные достижения. Факты мира сохраняются и для опоздавших игроков.
# True Ending снимает своё достижение, но ванильное сохраняется и у прежних победителей.
execute unless score #dragon sbs_core.era matches 1 if entity @a[advancements={minecraft:end/kill_dragon=true}] run scoreboard players set #dragon sbs_core.era 1

# Личные отметки книги следуют за миром. Сами Ока выдаёт SBS Core.
execute if score #gravitite tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/gravitite=false}] run advancement grant @s only sbs_core:era_8/gravitite
execute if score #exotic_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/exotic_eye=false}] run advancement grant @s only sbs_core:era_8/exotic_eye
execute if score #wither_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/wither_eye=false}] run advancement grant @s only sbs_core:era_8/wither_eye
execute if score #guardian_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/guardian_eye=false}] run advancement grant @s only sbs_core:era_8/guardian_eye
execute if score #magical_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/magical_eye=false}] run advancement grant @s only sbs_core:era_8/magical_eye
execute if score #cold_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/cold_eye=false}] run advancement grant @s only sbs_core:era_8/cold_eye
execute if score #lost_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/lost_eye=false}] run advancement grant @s only sbs_core:era_8/lost_eye
execute if score #rogue_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/rogue_eye=false}] run advancement grant @s only sbs_core:era_8/rogue_eye
execute if score #evil_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/evil_eye=false}] run advancement grant @s only sbs_core:era_8/evil_eye
execute if score #corrupted_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/corrupted_eye=false}] run advancement grant @s only sbs_core:era_8/corrupted_eye
execute if score #cryptic_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/cryptic_eye=false}] run advancement grant @s only sbs_core:era_8/cryptic_eye
execute if score #black_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/black_eye=false}] run advancement grant @s only sbs_core:era_8/black_eye
execute if score #witch_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/witch_eye=false}] run advancement grant @s only sbs_core:era_8/witch_eye
execute if score #old_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/old_eye=false}] run advancement grant @s only sbs_core:era_8/old_eye
execute if score #nether_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/nether_eye=false}] run advancement grant @s only sbs_core:era_8/nether_eye
execute if score #undead_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/undead_eye=false}] run advancement grant @s only sbs_core:era_8/undead_eye
execute if score #cursed_eye tlr_eyes matches 1 as @a[advancements={sbs_core:era_8/cursed_eye=false}] run advancement grant @s only sbs_core:era_8/cursed_eye

# Считаем разные испытания только после четырёх обязательных побед.
execute unless score #exotic_eye tlr_eyes matches 1 run return 0
execute unless score #wither_eye tlr_eyes matches 1 run return 0
execute unless score #guardian_eye tlr_eyes matches 1 run return 0
execute unless score #magical_eye tlr_eyes matches 1 run return 0
scoreboard players set #trials sbs_core.era 0
execute if score #cold_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #lost_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #rogue_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #evil_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #corrupted_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #cryptic_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #black_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #witch_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #old_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #nether_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #undead_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute if score #cursed_eye tlr_eyes matches 1 run scoreboard players add #trials sbs_core.era 1
execute unless score #trials sbs_core.era matches 8.. run return 0

execute as @a[advancements={sbs_core:era_8/eyes=false}] run advancement grant @s only sbs_core:era_8/eyes
execute if score #dragon sbs_core.era matches 1 as @a[advancements={sbs_core:era_8/dragon=false}] run advancement grant @s only sbs_core:era_8/dragon
