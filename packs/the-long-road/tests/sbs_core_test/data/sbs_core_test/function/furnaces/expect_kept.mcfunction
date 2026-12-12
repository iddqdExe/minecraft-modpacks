# Макрос: печь ~$(dx) ~ ~2 ничего не сплавила — выход пуст, во входе остался $(item).
$execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~$(dx) ~ ~2 container.0 $(item) unless items block ~$(dx) ~ ~2 container.2 * run tellraw @a "SBS-TEST PASS $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~$(dx) ~ ~2 container.0 $(item) run tellraw @a "SBS-TEST FAIL $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~$(dx) ~ ~2 container.2 * run tellraw @a "SBS-TEST FAIL $(name)"
