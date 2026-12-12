# Победа до включения сборки не должна закрыть достижение навсегда.
advancement revoke @s only sbs_core:bosses/guardian_eye
execute if score #enabled tlr_eyes matches 1 unless score #guardian_eye tlr_eyes matches 1 run function sbs_core:eyes/grant/guardian_eye
