// В каждой группе перечислены именно ID рецептов. Состав и результаты берутся из JSON.
const ids = (ns, paths) => paths.trim().split(/\s+/).map(path => ns + ':' + path);
const o = paths => ids('oritech', paths);
const p = paths => ids('powah', paths);
const m = paths => ids('mekanism', paths);
const g = paths => ids('mekanismgenerators', paths);

export const base = [
  ...o(`
    nickel_ingot_from_smelting_raw_nickel platinum_ingot_from_smelting_raw_platinum magnetic_coil motor
    crafting/core1 crafting/core2 crafting/core3alt crafting/basicgen electrum_ingot crafting/energy
    crafting/pulverizer pulverizer/coal pulverizer/raw/iron pulverizer/raw/gold pulverizer/raw/copper
    crafting/foundry foundry/alloy/steel foundry/alloy/adamant foundry/alloy/duratium
    crafting/assembler assembler/motor crafting/centrifugealt centrifuge/carbon pulverizer/pearl_enderic
    pulverizer/quartz raw_silicon silicon_from_smelting_raw_silicon fluid_pipe crafting/addon/fluid
    crafting/packed_wheat_from_packing centrifuge/fluid/biopolymer centrifuge/fluid/plasticoil
    copper_reinforced_plating assembler/processingunit assembler/fluxgate assembler/enderlens
    compat/powah/energizing/fluxite compat/powah/energizing/energite crafting/electricfurnace
    machine_extender crafting/addon/eff crafting/addon/speed crafting/basicjetpackalt
    portable_tank industrial_support_beam crafting/refinerymodulealt crafting/refinery crafting/pump
    refinery/oilbase advanced_battery
  `),
  ...p(`
    crafting/dielectric_paste crafting/dielectric_rod crafting/dielectric_rod_h crafting/dielectric_casing
    crafting/capacitor_basic crafting/capacitor_basic_tiny crafting/capacitor_basic_large
    crafting/furnator_starter crafting/furnator_basic crafting/cable_starter crafting/energizing_orb
    crafting/energizing_rod_starter crafting/energizing_rod_basic energizing/energized_steel
    energizing/blazing_crystal_2 crafting/blazing_crystal_block crafting/energy_cell_basic
    crafting/capacitor_hardened crafting/energy_cell_hardened crafting/capacitor_blazing
    crafting/energy_cell_blazing smelting/uraninite_from_raw
  `),
];

export const industry = m(`
  processing/osmium/ingot/from_raw_smelting processing/tin/ingot/from_raw_smelting
  metallurgic_infuser steel_casing configurator chemical_conversion/redstone/from_dust control_circuit/basic
  metallurgic_infusing/alloy/infused control_circuit/advanced transmitter/universal_cable/basic
  transmitter/pressurized_tube/basic transmitter/mechanical_pipe/basic transmitter/logistical_transporter/basic
  crusher enrichment_chamber purification_chamber processing/iron/dust/from_ingot
  processing/gold/dust/from_ingot processing/osmium/dust/from_ingot electrolytic_core
  electrolytic_separator electric_pump separator/water
  enriching/enriched/diamond chemical_conversion/diamond/from_enriched metallurgic_infusing/alloy/reinforced
  control_circuit/elite chemical_injection_chamber energy_tablet thermal_evaporation/block
  thermal_evaporation/controller thermal_evaporation/valve resistive_heater
  transmitter/thermodynamic_conductor/basic evaporating/brine separator/brine chemical_tank/basic
  chemical_infuser chemical_infusing/hydrogen_chloride
  crushing/obsidian_to_dust processing/refined_obsidian/dust/from_obsidian_dust
  enriching/enriched/refined_obsidian chemical_conversion/refined_obsidian/from_enriched
  metallurgic_infusing/alloy/atomic control_circuit/ultimate teleportation_core osmium_compressor
  chemical_conversion/osmium_from_ingot processing/refined_obsidian/ingot/from_dust
  crushing/sulfur/to_dust personal_chest dynamic_tank chemical_oxidizer oxidizing/sulfur_dioxide
  chemical_infusing/sulfur_trioxide fluid_tank/basic rotary_condensentrator rotary/water_vapor
  chemical_infusing/sulfuric_acid chemical_dissolution_chamber chemical_washer chemical_crystallizer
`);

export const direct = m('processing/iron/clump/from_ore processing/iron/shard/from_ore');
// Отделяем этот поток от пыли железа для электролитического ядра и раннего железа.
export const line = m(`
  processing/iron/slurry/dirty/from_ore processing/iron/slurry/clean processing/iron/crystal/from_slurry
  processing/iron/shard/from_crystal processing/iron/clump/from_shard processing/iron/dirty_dust/from_clump
  processing/iron/dust/from_dirty_dust processing/iron/ingot/from_dust_smelting
`);

export const reactors = {
  powah: p('crafting/reactor_starter'),
  oritech: o(`
    crafting/laserarm target_designator crafting/atomicforge atomicforge/urandust assembler/uranpelletbasic
    reactor_wall nuclear_reactor_controller item_pipe crafting/fuelport crafting/energyport
    reactor_rod reactor_heat_vent reactorgen/pellet
  `),
  mekanism: [
    ...m(`
      processing/lead/ingot/from_raw_smelting processing/uranium/ingot/from_raw_smelting
      processing/uranium/yellow_cake_uranium processing/uranium/uranium_oxide
      processing/uranium/hydrofluoric_acid processing/uranium/sulfuric_acid
      isotopic_centrifuge processing/uranium/fissile_fuel radioactive_waste_barrel
    `),
    ...g('fission_reactor/casing fission_reactor/port fission_reactor/fuel_assembly fission_reactor/control_rod_assembly'),
  ],
};

export const upper = [
  ...p('energizing/niotic_crystal energizing/spirited_crystal energizing/nitro_crystal'),
  ...o(`
    crafting/core4 crafting/core5 crafting/core6 crafting/core7 crafting/crusher atomicforge/wafer
    atomicforge/advcomputer atomicforge/aicomputer atomicforge/compensator dubious_container
    assembler/superconductor overcharged_crystal atomicforge/prometheum crafting/destroyer crafting/deepdrill
    crafting/augment/basic crafting/augment/advanced crafting/augment/applicator crafting/augment/arcane
    refinery/carbonsheet assembler/ionthruster crafting/particlemotor crafting/particlecontroller
    refinery/lavaalt centrifuge/fluid/unholyai crafting/droneport crafting/droneportalt
  `),
];

export const generators = [
  ...m('crushing/biofuel/apple'),
  ...g('generator/bio generator/heat generator/wind solar_panel generator/solar generator/advanced_solar generator/gas_burning'),
];
