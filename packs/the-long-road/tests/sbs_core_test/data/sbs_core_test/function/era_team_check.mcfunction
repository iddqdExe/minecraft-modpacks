# Проверка команды (по расписанию из era, через 2 тика): игрок, покинувший команду, снова в sbs_road.
execute if entity @a[tag=sbs_test_era,team=sbs_road] run tellraw @a "SBS-TEST PASS era team rejoin"
execute unless entity @a[tag=sbs_test_era,team=sbs_road] run tellraw @a "SBS-TEST FAIL era team rejoin"
tag @a remove sbs_test_era
