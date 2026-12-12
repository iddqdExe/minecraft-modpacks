# Победа до включения сборки не должна закрыть достижение навсегда.
advancement revoke @s only sbs_core:bosses/magical_eye
execute if score #enabled tlr_eyes matches 1 unless score #magical_eye tlr_eyes matches 1 run function sbs_core:eyes/grant/magical_eye
