# Макрос: в выходе печи ~$(dx) ~ ~2 лежит $(item).
$execute at @e[type=marker,tag=sbs_test,limit=1] if items block ~$(dx) ~ ~2 container.2 $(item) run tellraw @a "SBS-TEST PASS $(name)"
$execute at @e[type=marker,tag=sbs_test,limit=1] unless items block ~$(dx) ~ ~2 container.2 $(item) run tellraw @a "SBS-TEST FAIL $(name)"
