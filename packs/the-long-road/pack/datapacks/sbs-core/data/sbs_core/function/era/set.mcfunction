# Флаг эпохи (макрос: n, name, sub): поднимает #world sbs_core.era до n и показывает титр всем.
# Повторное открытие другой партией не понижает эпоху и не показывает титр ещё раз.
$execute if score #world sbs_core.era matches $(n).. run return 0
$scoreboard players set #world sbs_core.era $(n)
function sbs_lives:refill
$title @a subtitle {"text":"$(sub)"}
$title @a title {"text":"Эпоха $(n) · $(name)","color":"gold"}
