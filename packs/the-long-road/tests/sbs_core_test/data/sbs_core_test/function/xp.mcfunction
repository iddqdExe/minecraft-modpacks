# Опыт с руды. Алмазная руда всегда падает блоком, поэтому при поломке опыта не даёт, как с шёлковым касанием:
# иначе «поставил — сломал» даёт опыт без конца. Угольная руда — контроль: опыт есть, значит проверка его видит.
# setblock … destroy ломает блок так же, как бур Create: с выпадением опыта.
execute at @e[type=marker,tag=sbs_test,limit=1] run kill @e[type=experience_orb,distance=..24]
function sbs_core_test:xp_break {dx:2,block:"minecraft:coal_ore",want:"if",other:"unless",name:"xp coal_ore drops xp"}
function sbs_core_test:xp_break {dx:5,block:"minecraft:diamond_ore",want:"unless",other:"if",name:"xp diamond_ore no xp"}
function sbs_core_test:xp_break {dx:8,block:"minecraft:deepslate_diamond_ore",want:"unless",other:"if",name:"xp deepslate_diamond_ore no xp"}
execute at @e[type=marker,tag=sbs_test,limit=1] run kill @e[type=experience_orb,distance=..24]
