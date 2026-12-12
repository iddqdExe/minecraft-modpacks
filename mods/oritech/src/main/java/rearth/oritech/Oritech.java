package rearth.oritech;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.fml.config.ModConfig;
import rearth.oritech.port.neo.capabilities.RegisterCapabilitiesEvent;
import rearth.oritech.port.neo.registries.DeferredRegister;
import rearth.oritech.port.neo.registries.datamaps.DataMaps;
import rearth.oritech.port.neo.registries.datamaps.RegisterDataMapTypesEvent;
import rearth.oritech.init.world.BiomeModifierContent;
import rearth.oritech.init.compat.jei.OritechJeiRecipeServerSync;
import rearth.oritech.util.MachineControllerLifecycle;
import rearth.oritech.util.MachineLoadQueue;
import rearth.oritech.port.neo.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import rearth.oritech.api.networking.NetworkManager;
import rearth.oritech.block.behavior.AcceleratorBlockImpactBehavior;
import rearth.oritech.block.behavior.EndericLaserBlockBehavior;
import rearth.oritech.block.behavior.EndericLaserEntityBehavior;
import rearth.oritech.block.behavior.MachineAddonSplicerBehavior;
import rearth.oritech.block.blocks.pipes.energy.EnergyPipeBlock;
import rearth.oritech.block.blocks.pipes.energy.SuperConductorBlock;
import rearth.oritech.block.blocks.pipes.fluid.FluidPipeBlock;
import rearth.oritech.block.blocks.pipes.item.ItemPipeBlock;
import rearth.oritech.block.entity.accelerator.AcceleratorParticleLogic;
import rearth.oritech.block.entity.augmenter.PlayerAugments;
import rearth.oritech.block.entity.interaction.EnergyTransmissionPoleEntity;
import rearth.oritech.block.entity.pipes.GenericPipeInterfaceEntity;
import rearth.oritech.client.init.ModScreens;
import rearth.oritech.config.OritechConfig;
import rearth.oritech.config.OritechStartupConfig;
import rearth.oritech.init.*;
import rearth.oritech.init.datamap.DataMapContent;
import rearth.oritech.init.datapack.AugmentContent;
import rearth.oritech.init.recipes.RecipeContent;
import rearth.oritech.init.world.FeatureContent;
import rearth.oritech.item.tools.ElectricMaceItem;
import rearth.oritech.item.tools.armor.ExoArmorItem;
import rearth.oritech.item.tools.harvesting.PromethiumAxeItem;
import rearth.oritech.item.tools.harvesting.PromethiumPickaxeItem;
import rearth.oritech.item.tools.util.ArmorEventHandler;
import rearth.oritech.util.LaserMachinePlayer;
import rearth.oritech.util.ServerZiplineHandler;
import rearth.oritech.util.ResonatorSearch;

/** Порт: точка входа Fabric вместо @Mod NeoForge; события NeoForge заменены событиями Fabric API. */
public final class Oritech implements ModInitializer {

    public static final String MOD_ID = "oritech";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {

        LOGGER.info("Hello from Oritech!");

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.COMMON, OritechConfig.COMMON_SPEC);
        ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.STARTUP, OritechStartupConfig.STARTUP_SPEC);

        // codecs for reflective builders
        NetworkManager.loadDefaultCodecs();

        // registrations (порядок реестров выставляет DeferredRegister.registerPending, как NeoForge)
        ItemContent.ITEMS.register();
        BlockContent.BLOCKS.register();
        BlockContent.BLOCK_ITEMS.register();
        BlockEntitiesContent.BLOCK_ENTITY_TYPES.register();
        ToolsContent.EQUIPMENT.register();

        ItemGroups.TABS.register();
        SoundContent.SOUND_EVENTS.register();
        LootContent.LOOT_FUNCTIONS.register();
        EntitiesContent.ENTITY_TYPES.register();
        ComponentContent.COMPONENTS.register();
        FeatureContent.FEATURES.register();
        ModScreens.MENUS.register();
        RecipeContent.RECIPE_SERIALIZERS.register();
        RecipeContent.RECIPE_TYPES.register();

        FluidContent.FLUID_TYPES.register();
        FluidContent.FLUIDS.register();
        FluidContent.FLUID_BLOCKS.register();
        FluidContent.BUCKET_ITEMS.register();

        // post processing / extra registrations
        BlockContent.AddBlockItems();

        DeferredRegister.registerPending();
        AttachmentContent.init();
        AugmentContent.registerDataPackRegistries();
        DataMapContent.registerDataMapTypes(new RegisterDataMapTypesEvent());
        DataMaps.init(id("data_maps"));
        BiomeModifierContent.register();

        var capabilities = new RegisterCapabilitiesEvent();
        BlockEntitiesContent.registerBlockEntityCapabilities(capabilities);
        ToolsContent.registerItemCapabilities(capabilities);
        ToolsContent.modifyDefaultComponents();
        CompostableContent.register();
        OritechJeiRecipeServerSync.register();

        // register networking
        addNetworkHandlers();

        // runtime events
        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(this::onServerStopped);
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTickPost);
        ServerTickEvents.END_LEVEL_TICK.register(this::onLevelTickPost);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::allowDamage);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            onPlayerMined(level, player, pos, state);
            return true;
        });
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) -> ArmorEventHandler.processEvent(entity, slot, from, to));
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof MachineControllerLifecycle) MachineLoadQueue.enqueue(blockEntity);
        });
        ServerTickEvents.START_LEVEL_TICK.register(MachineLoadQueue::process);

        commonSetup();

        LOGGER.info("All events registered to the event busses");
    }

    private void commonSetup() {
        EndericLaserBlockBehavior.registerDefaults();
        EndericLaserEntityBehavior.registerDefaults();
        MachineAddonSplicerBehavior.registerDefaults();
        AcceleratorBlockImpactBehavior.registerDefaults();
        BlockContent.registerDispenserBehaviors();
    }

    private void onServerTickPost(MinecraftServer server) {
        AcceleratorParticleLogic.onTickEnd();
        ResonatorSearch.tick();
    }

    // NeoForge: LevelTickEvent.Post и PlayerTickEvent.Post. В Fabric нет события тика игрока —
    // после тика уровня обходим его игроков (тот же тик, порядок внутри тика чуть другой).
    private void onLevelTickPost(ServerLevel serverLevel) {
        ElectricMaceItem.processLightningEvents(serverLevel);
        PromethiumAxeItem.onTick(serverLevel);
        for (var serverPlayer : serverLevel.players()) {
            ServerZiplineHandler.onPlayerTick(serverPlayer);
            PlayerAugments.serverTickAugments(serverPlayer);
        }
    }

    private boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        return !ExoArmorItem.CancelFallDamage(source, entity);
    }

    private void onPlayerMined(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            PromethiumPickaxeItem.preMine(serverLevel, pos, state, serverPlayer);
        }
    }

    private void onServerStopped(MinecraftServer server) {
        ResonatorSearch.clear();
        MachineLoadQueue.clear();
    }

    private void onServerStarted(MinecraftServer server) {
        // load pipe data to memory
        server.getAllLevels().forEach(this::loadLevelPipeData);
    }

    private void addNetworkHandlers() {
        final PayloadRegistrar registrar = new PayloadRegistrar("1");
        NetworkManager.initClientBound(registrar);
        NetworkManager.initServerBound(registrar);
    }

    private void loadLevelPipeData(ServerLevel level) {
        var dimId = level.dimension().identifier();
        var result = level.getDataStorage().computeIfAbsent(GenericPipeInterfaceEntity.PipeNetworkData.ENERGY_TYPE);
        EnergyPipeBlock.ENERGY_PIPE_DATA.put(dimId, result);

        var fluidResult = level.getDataStorage().computeIfAbsent(GenericPipeInterfaceEntity.PipeNetworkData.FLUID_TYPE);
        FluidPipeBlock.FLUID_PIPE_DATA.put(dimId, fluidResult);

        var itemResult = level.getDataStorage().computeIfAbsent(GenericPipeInterfaceEntity.PipeNetworkData.ITEM_TYPE);
        ItemPipeBlock.ITEM_PIPE_DATA.put(dimId, itemResult);

        var superConductorResult = level.getDataStorage().computeIfAbsent(GenericPipeInterfaceEntity.PipeNetworkData.SUPERCONDUCTOR_TYPE);
        SuperConductorBlock.SUPERCONDUCTOR_DATA.put(dimId, superConductorResult);

        var energyTransmissionPoleResult = level.getDataStorage().computeIfAbsent(EnergyTransmissionPoleEntity.PoleNetworkData.TYPE);
        EnergyTransmissionPoleEntity.POLE_NETWORK_DATA.put(dimId, energyTransmissionPoleResult);
    }
}
