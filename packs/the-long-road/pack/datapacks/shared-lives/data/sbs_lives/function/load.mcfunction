# Объективы: пул и счётчик смертей
scoreboard objectives add sbs_lives dummy
scoreboard objectives add sbs_lives.deaths deathCount
# Первый запуск в этом мире — выставляем пул по умолчанию
execute unless score #init sbs_lives matches 1 run function sbs_lives:init
# Полоска с жизнями сверху экрана
bossbar add sbs_lives:pool "Жизни команды"
bossbar set sbs_lives:pool color red
function sbs_lives:update_bar
