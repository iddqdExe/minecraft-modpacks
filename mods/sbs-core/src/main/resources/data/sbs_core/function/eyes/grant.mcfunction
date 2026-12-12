# Аргументы передают только функции grant/<id>. Предмет разбирается после проверки модов.
execute unless score #enabled tlr_eyes matches 1 run return 0
execute unless entity @s[type=minecraft:player] run return 0
$execute if score #$(id) tlr_eyes matches 1 run return 0
$scoreboard players set #$(id) tlr_eyes 1
$give @s endrem:$(id) 1
$tellraw @a [{"text":"Команда открыла ","color":"gold"},{"translate":"item.endrem.$(id)","color":"aqua"},{"text":" • "},{"selector":"@s"}]
