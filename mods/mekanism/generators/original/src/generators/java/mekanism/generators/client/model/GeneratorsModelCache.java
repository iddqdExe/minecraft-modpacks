package mekanism.generators.client.model;

import mekanism.port.core.client.BlockStateModelPartHelper;
import mekanism.common.Mekanism;
import mekanism.generators.common.MekanismGenerators;

public class GeneratorsModelCache {

    public static final GeneratorsModelCache INSTANCE = new GeneratorsModelCache();

    public final BlockStateModelPartHelper WIND_GENERATOR_BLADES = new BlockStateModelPartHelper(MekanismGenerators.rl("block/wind_generator_blades"));
    public final BlockStateModelPartHelper ENERGY_CORE = new BlockStateModelPartHelper(Mekanism.rl("block/energy_core"));

    public static void init() {
        // Регистрация дополнительных моделей при инициализации INSTANCE.
    }

    private GeneratorsModelCache() {
    }
}