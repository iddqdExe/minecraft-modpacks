# Измельчитель Oritech (эпоха 6): три машины над рядом печей, с запасом энергии и предметом во входном слоте.
# Энергия и слоты — NBT машины Oritech: energy/capacity (long), items[0] — вход, items[1..2] — выход.
# Проверка — pulverizer_check по расписанию из run через 200 тиков.
function sbs_core_test:pulverizer_rig {dx:2,item:"minecraft:raw_iron"}
function sbs_core_test:pulverizer_rig {dx:4,item:"minecraft:diamond_ore"}
function sbs_core_test:pulverizer_rig {dx:6,item:"minecraft:ancient_debris"}
