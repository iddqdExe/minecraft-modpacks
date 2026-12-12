# Проверка печей (по расписанию из run, через 300 тиков).
function sbs_core_test:furnaces/expect {dx:0,item:"primity:cast_iron_ingot",name:"furnace raw_iron -> cast iron"}
function sbs_core_test:furnaces/expect {dx:1,item:"primity:cast_iron_ingot",name:"blast raw_iron -> cast iron"}
function sbs_core_test:furnaces/expect {dx:2,item:"primity:cast_iron_ingot",name:"blast iron_ore -> cast iron"}
function sbs_core_test:furnaces/expect {dx:3,item:"minecraft:gold_nugget",name:"blast raw_gold -> gold nugget"}
function sbs_core_test:furnaces/expect {dx:4,item:"primity:cast_iron_ingot",name:"furnace crushed_raw_iron -> cast iron"}
function sbs_core_test:furnaces/expect {dx:5,item:"minecraft:gold_nugget",name:"furnace crushed_raw_gold -> gold nugget"}
function sbs_core_test:furnaces/expect {dx:6,item:"minecraft:iron_ingot",name:"blast crushed_raw_iron -> iron"}
function sbs_core_test:furnaces/expect {dx:7,item:"minecraft:gold_ingot",name:"blast crushed_raw_gold -> gold"}
tellraw @a "SBS-TEST done"
