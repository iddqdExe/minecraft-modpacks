# Core RPG проверяет личные достижения. Факты мира сохраняются и для опоздавших игроков.
# Читаем общие результаты через предикаты. Пока табло ещё нет, значение равно нулю.
# Новички тоже получают достижения. Повторный запуск и перезагрузка не дублируют выдачу.
schedule function sbs_core:era_7/sync 5s replace
execute if predicate sbs_core:era_7/five as @a[advancements={sbs_core:era_7/five=false}] run advancement grant @s only sbs_core:era_7/five
execute if predicate sbs_core:era_7/reactor as @a[advancements={sbs_core:era_7/reactor=false}] run advancement grant @s only sbs_core:era_7/reactor
