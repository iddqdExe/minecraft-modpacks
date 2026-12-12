# Флаг эпохи (макрос: n, name, sub): поднимает #world sbs_core.era до n и показывает титр всем.
# Номер не выше текущего ничего не меняет: JustQuests выдаёт награду врат каждому игроку команды, в том числе позже.
$execute if score #world sbs_core.era matches $(n).. run return 0
$scoreboard players set #world sbs_core.era $(n)
$title @a subtitle {"text":"$(sub)"}
$title @a title {"text":"Эпоха $(n) · $(name)","color":"gold"}
