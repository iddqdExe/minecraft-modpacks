package owmii.powah;

import me.shedaniel.autoconfig.ConfigHolder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import owmii.powah.api.FluidCoolantConfig;
import owmii.powah.api.MagmatorFuelValue;
import owmii.powah.api.PassiveHeatSourceConfig;
import owmii.powah.api.SolidCoolantConfig;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tiles;
import owmii.powah.block.cable.CableNet;
import owmii.powah.block.reactor.ReactorPartBlockEntity;
import owmii.powah.components.PowahComponents;
import owmii.powah.config.v2.PowahConfig;
import owmii.powah.entity.Entities;
import owmii.powah.inventory.Containers;
import owmii.powah.item.CreativeTabs;
import owmii.powah.item.Itms;
import owmii.powah.lib.block.IInventoryHolder;
import owmii.powah.lib.block.ITankHolder;
import owmii.powah.lib.block.PowahBaseEnergyStorageBlockEntity;
import owmii.powah.lib.datamap.DataMaps;
import owmii.powah.lib.item.IEnergyContainingItem;
import owmii.powah.lib.logistics.energy.EnergyItemHandler;
import owmii.powah.network.Network;
import owmii.powah.recipe.ReactorFuel;
import owmii.powah.recipe.Recipes;
import owmii.powah.util.Wrench;
import owmii.powah.world.gen.Features;
import team.reborn.energy.api.EnergyStorage;

public class Powah implements ModInitializer {
    public static final String MOD_ID = "powah";
    private static final ConfigHolder<PowahConfig> CONFIG = PowahConfig.register();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static PowahConfig config() {
        return CONFIG.getConfig();
    }

    @Override
    public void onInitialize() {
        // Порядок как у реестров NeoForge: компоненты до предметов, блоки до предметов (Blcks добавляет BlockItem в Itms.DR).
        PowahComponents.register(Powah::id);
        Blcks.DR.register();
        Itms.DR.register();
        Tiles.DR.register();
        Containers.DR.register();
        Entities.DR.register();
        Recipes.DR_SERIALIZER.register();
        Recipes.DR_TYPE.register();
        CreativeTabs.DR.register();

        registerTransfer();
        Network.register();
        registerDataMaps();
        Features.registerBiomeModifications();

        // В NeoForge: OnDatapackSyncEvent#sendRecipes. Клиенту рецепты зарядки нужны для JEI и экрана.
        RecipeSynchronization.synchronizeRecipeSerializer(Recipes.ENERGIZING_SERIALIZER.get());

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (Wrench.removeWithWrench(player, level, hand, hitResult)) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        ServerChunkEvents.CHUNK_UNLOAD.register(CableNet::removeChunk);
    }

    private static void registerDataMaps() {
        DataMaps.register(ReactorFuel.DATA_MAP_TYPE);
        DataMaps.register(SolidCoolantConfig.DATA_MAP_TYPE);
        DataMaps.register(PassiveHeatSourceConfig.BLOCK_DATA_MAP);
        DataMaps.register(PassiveHeatSourceConfig.FLUID_DATA_MAP);
        DataMaps.register(FluidCoolantConfig.DATA_MAP_TYPE);
        DataMaps.register(MagmatorFuelValue.DATA_MAP_TYPE);
        DataMaps.init(id("data_maps"));
    }

    /**
     * В NeoForge — RegisterCapabilitiesEvent. Здесь провайдеры проверяют тип BlockEntity при запросе,
     * поэтому подставные BlockEntity для определения класса не нужны. Регистрируем по блокам Powah, а не по типам
     * BlockEntity: у блоков реактора два типа (ядро и часть), и регистрация по типам давала дубли.
     */
    private static void registerTransfer() {
        var blocks = Blcks.DR.getEntries().stream().map(entry -> (Block) entry.get()).toArray(Block[]::new);

        EnergyStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            // Части реактора отдают энергию ядра, только если это выход энергии
            if (be instanceof ReactorPartBlockEntity part) {
                return part.isExtractor() ? part.getCoreEnergyStorage() : null;
            }
            if (be instanceof PowahBaseEnergyStorageBlockEntity<?> storage) {
                return storage.getExternalStorage(side);
            }
            return null;
        }, blocks);
        ItemStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            if (be instanceof ReactorPartBlockEntity part) {
                return part.getCoreItemHandler();
            }
            if (be instanceof IInventoryHolder holder && holder.getInventory().size() > 0) {
                return holder.getInventory();
            }
            return null;
        }, blocks);
        FluidStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            if (be instanceof ReactorPartBlockEntity part) {
                return part.getCoreFluidHandler();
            }
            if (be instanceof ITankHolder holder) {
                return holder.getTank().asFabricStorage();
            }
            return null;
        }, blocks);

        for (var entry : Itms.DR.getEntries()) {
            if (entry.get() instanceof IEnergyContainingItem energyContainingItem) {
                EnergyStorage.ITEM.registerForItems(
                        (stack, context) -> new EnergyItemHandler(context, energyContainingItem.getEnergyInfo()),
                        entry.get());
            }
        }
    }
}
