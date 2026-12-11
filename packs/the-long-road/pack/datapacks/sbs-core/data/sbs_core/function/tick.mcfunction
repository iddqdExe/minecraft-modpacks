# Сердца по уровню. @e[type=player] — только живые игроки: мёртвых не трогаем до возрождения
execute as @e[type=player] run function sbs_core:hearts/check
