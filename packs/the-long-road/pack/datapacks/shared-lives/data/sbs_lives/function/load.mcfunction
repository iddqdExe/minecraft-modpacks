# Объективы: пул и счётчик смертей
scoreboard objectives add sbs_lives dummy
scoreboard objectives add sbs_lives.deaths deathCount
# Первый запуск в этом мире — выставляем пул по умолчанию
execute unless score #init sbs_lives matches 1 run function sbs_lives:init
# /trigger lives — узнать число жизней; доступно всем игрокам без прав оператора
scoreboard objectives add lives trigger
# Раньше жизни показывала полоса сверху экрана — убираем её из старых миров
bossbar remove sbs_lives:pool
