# Макрос: блок $(block) в ~$(dx) ~ ~7 добывается инструментом $(tool) в сундук ~$(dx) ~ ~5. Ждём $(keep), не ждём $(drop).
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~5 minecraft:chest
$execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~$(dx) ~ ~7 $(block)
$execute at @e[type=marker,tag=sbs_test,limit=1] run loot replace block ~$(dx) ~ ~5 container.0 mine ~$(dx) ~ ~7 $(tool)
$execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~$(dx) ~ ~5 container.* $(keep) unless items block ~$(dx) ~ ~5 container.* $(drop) run tellraw @a "SBS-TEST PASS $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~$(dx) ~ ~5 container.* $(keep) run tellraw @a "SBS-TEST FAIL $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~$(dx) ~ ~5 container.* $(drop) run tellraw @a "SBS-TEST FAIL $(name)"
