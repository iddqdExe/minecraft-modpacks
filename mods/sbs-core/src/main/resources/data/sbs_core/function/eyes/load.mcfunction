# Повторное добавление objective не меняет счёт. Даже после смены состава модов сохраняем все Ока.
scoreboard objectives add tlr_eyes dummy
scoreboard players set #enabled tlr_eyes 0
# Без модов Fabric не загрузит предикат. Его ID разрешаем только при вызове макроса:
# иначе 26.3 отвергает на этапе разбора всю функцию load вместе с тегом minecraft:load.
function sbs_core:eyes/enable {predicate:"sbs_core:eyes/enabled"}
