# Без tlr_eyes предикат читает 0. Повторный запуск после /reload заменяет старое расписание.
schedule function sbs_core:era_8/watch 5s replace
execute if entity @a if predicate sbs_core:era_8/enabled run function sbs_core:era_8/sync
