package rearth.oritech;

import com.mojang.blaze3d.platform.InputConstants;
import earth.terrarium.athena.api.client.models.FactoryManager;
import rearth.oritech.client.renderers.models.ColoredConnectedBlockModel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import rearth.oritech.init.compat.jei.OritechJeiRecipeSync;
import rearth.oritech.port.neo.client.network.ClientPacketDistributor;
import rearth.oritech.port.neo.client.network.ClientPayloadHandlers;
import rearth.oritech.port.neo.registries.datamaps.DataMapSyncPayload;
import rearth.oritech.port.neo.registries.datamaps.DataMaps;
import net.neoforged.fml.config.ModConfig;
import org.jspecify.annotations.Nullable;
import rearth.oritech.block.entity.augmenter.PlayerAugments;
import rearth.oritech.client.cablesurfer.ActiveCableRenderer;
import rearth.oritech.client.cablesurfer.ClientZiplineHandler;
import rearth.oritech.client.cablesurfer.ZiplineFxHandler;
import rearth.oritech.client.init.*;
import rearth.oritech.client.renderers.BlockOutlineRenderer;
import rearth.oritech.client.renderers.OreFinderRenderer;
import rearth.oritech.client.renderers.MachineOutlineRenderer;
import rearth.oritech.client.renderers.PortableTankItemRenderer;
import rearth.oritech.client.renderers.ResonatorRenderer;
import rearth.oritech.client.ui.AugmentSelectionScreen;
import rearth.oritech.client.ui.render.PreviewBlockRenderTypes;
import rearth.oritech.init.ToolsContent;
import rearth.oritech.item.tools.EndericRailgunItem;
import rearth.oritech.item.tools.harvesting.PromethiumPickaxeItem;
import rearth.oritech.item.tools.util.ClientTickableItem;

import java.util.List;
import java.util.Set;

/** Порт: клиентская точка входа Fabric вместо @Mod(dist = CLIENT) NeoForge. */
public final class OritechClient implements ClientModInitializer {

    // Порт: KeyMapping.Category.register — категория попадает в список настроек управления
    public static final KeyMapping.Category ORITECH_KEYS_CATEGORY = KeyMapping.Category.register(Oritech.id("keys"));
    public static final KeyMapping AUGMENT_SELECTOR = new KeyMapping("key.oritech.augment_screen", InputConstants.KEY_G, ORITECH_KEYS_CATEGORY);

    public static AugmentSelectionScreen activeScreen = null;

    public static boolean laserActive = false;

    @Override
    public void onInitializeClient() {
        Oritech.LOGGER.info("Oritech client initialization");

        FactoryManager.register(Oritech.id("colored_ctm"), ColoredConnectedBlockModel.TYPE);

        // Порт: экрана настроек NeoForge (ConfigurationScreen) на Fabric нет — настройки правятся в файле конфига
        ConfigRegistry.INSTANCE.register(Oritech.MOD_ID, ModConfig.Type.CLIENT, OritechClientConfig.CLIENT_SPEC);

        KeyMappingHelper.registerKeyMapping(AUGMENT_SELECTOR);

        // сеть: обработчики пакетов сервер → клиент и карты данных
        ClientPayloadHandlers.registerAll();
        ClientPlayNetworking.registerGlobalReceiver(DataMapSyncPayload.TYPE, (payload, context) -> {
            // на своём встроенном сервере значения уже общие — повторно не применяем
            if (!context.client().hasSingleplayerServer()) {
                DataMaps.applySync(payload);
            }
        });
        OritechJeiRecipeSync.register();

        ClientTickEvents.START_CLIENT_TICK.register(this::onPreClientTick);
        ClientTickEvents.END_CLIENT_TICK.register(this::onPostClientTick);
        ClientPreAttackCallback.EVENT.register(this::onPreAttack);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> onPlayerLoggingIn(client));

        // регистрации клиента (в NeoForge — события шины мода)
        ModScreens.register();
        ModRenderers.register();
        ClientGuiRenderers.register();
        FluidModelContent.register();
        // Порт: в NeoForge — RegisterSpecialModelRendererEvent
        SpecialModelRenderers.ID_MAPPER.put(PortableTankItemRenderer.ID, PortableTankItemRenderer.Unbaked.MAP_CODEC);

        // мировой рендер: тросы, сканер руды, резонатор, контуры машин и блоков
        ActiveCableRenderer.register();
        ResonatorRenderer.register();
        OreFinderRenderer.register();
        MachineOutlineRenderer.register();
        BlockOutlineRenderer.register();
        PreviewBlockRenderTypes.register();

        // Порт: датаген NeoForge (GatherDataEvent) не переносится — сгенерированные ресурсы лежат в src/generated
    }

    private void onPlayerLoggingIn(Minecraft client) {
        if (client.player == null || !OritechClientConfig.showOracleIndexWarning.get() || FabricLoader.getInstance().isModLoaded("oracle_index")) return;

        client.player.sendSystemMessage(Component.translatable("message.oritech.oracle_index_missing"));
        OritechClientConfig.showOracleIndexWarning.set(false);
        OritechClientConfig.CLIENT_SPEC.save();
    }

    private void onPreClientTick(Minecraft client) {
        var player = client.player;
        if (client.player == null || client.level == null) return;

        tickClientItems(client);

        // ensure prometheum pick is animated correctly
        var stack = client.player.getMainHandItem();
        if (stack.getItem() instanceof PromethiumPickaxeItem pickaxeItem) {
            pickaxeItem.onHeldTick(stack, client.player, client.level);
        }

        // laser player use event
        if (laserActive && !client.options.keyAttack.isDown()) laserActive = false; // Порт: ЛКМ отпущена
        if (player.getMainHandItem().getItem() instanceof EndericRailgunItem && laserActive) {
            ClientPacketDistributor.sendToServer(new EndericRailgunItem.LaserPlayerUsePacket());
        } else {
            laserActive = false;
        }

        // used for augment UI
        if (AUGMENT_SELECTOR.consumeClick() && activeScreen == null) {
            activeScreen = new AugmentSelectionScreen();
            client.gui.setScreen(activeScreen);
        } else if (activeScreen != null && !InputConstants.isKeyDown(KeyMappingHelper.getBoundKeyOf(AUGMENT_SELECTOR).getValue())) {
            activeScreen.onClose();
        }

        for (var augment : PlayerAugments.getAllAugments(player.registryAccess()).values()) {
            if (augment.isEnabled((Player) player))
                augment.refreshClient(player);
        }
    }

    private static void tickClientItems(Minecraft client) {
        var player = client.player;
        var level = client.level;
        var inventory = player.getInventory();
        var selectedSlot = inventory.getSelectedSlot();
        var mainItems = inventory.getNonEquipmentItems();

        for (int i = 0; i < mainItems.size(); i++) {
            var slot = i == selectedSlot ? EquipmentSlot.MAINHAND : null;
            tickClientItem(mainItems.get(i), level, player, slot);
        }

        for (var slot : EquipmentSlot.VALUES) {
            if (slot == EquipmentSlot.MAINHAND) continue;
            tickClientItem(player.getItemBySlot(slot), level, player, slot);
        }
    }

    private static void tickClientItem(ItemStack stack, Level level, Player player, @Nullable EquipmentSlot slot) {
        if (stack.isEmpty()) return;

        if (stack.getItem() instanceof ClientTickableItem item) {
            item.clientInventoryTick(stack, level, player, slot);
        }
    }

    private void onPostClientTick(Minecraft client) {
        ClientZiplineHandler.onClientTick();
        ZiplineFxHandler.tick();
    }

    // Порт: в NeoForge — InputEvent.MouseButton.Pre (нажатие ЛКМ включало лазер и отменяло атаку).
    // В Fabric: атака с рейлганом в руке отменяется, а лазер горит, пока зажата клавиша атаки.
    private boolean onPreAttack(Minecraft client, LocalPlayer player, int clickCount) {
        if (client.gui.screen() != null || !(player.getMainHandItem().getItem() instanceof EndericRailgunItem)) return false;
        laserActive = true;
        return true;
    }
}
