# Вентилятор Create над лавой (массовая плавка): дроблёное железо должно стать чугуном, а не железом;
# алмазная руда и пыль должны пройти целыми — рецептов печей у них нет, и Create сжёг бы их без огнестойкости.
# Мотор → вентилятор → лава; предмет ниже по потоку, за пределом растекания лавы; стенка не даёт потоку унести его.
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~-2 ~ ~11 ~12 ~2 ~17 minecraft:air
execute at @e[type=marker,tag=sbs_test,limit=1] run kill @e[type=item,distance=..24]
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~0 ~ ~14 create:creative_motor[facing=east]{ScrollValue:256}
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~1 ~ ~14 create:encased_fan[facing=east]
execute at @e[type=marker,tag=sbs_test,limit=1] run setblock ~2 ~ ~14 minecraft:lava
execute at @e[type=marker,tag=sbs_test,limit=1] run fill ~10 ~ ~14 ~10 ~1 ~14 minecraft:stone
execute at @e[type=marker,tag=sbs_test,limit=1] run summon minecraft:item ~8.5 ~ ~14.5 {Item:{id:"create:crushed_raw_iron",count:1},PickupDelay:32767,Tags:["sbs_test_fan"]}
execute at @e[type=marker,tag=sbs_test,limit=1] run summon minecraft:item ~8.5 ~ ~14.5 {Item:{id:"minecraft:diamond_ore",count:1},PickupDelay:32767,Tags:["sbs_test_fan"]}
execute at @e[type=marker,tag=sbs_test,limit=1] run summon minecraft:item ~8.5 ~ ~14.5 {Item:{id:"sbs_core:diamond_dust",count:1},PickupDelay:32767,Tags:["sbs_test_fan"]}
