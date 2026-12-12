package mekanism.client;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import mekanism.client.recipe_viewer.RVTransferUtils;
import mekanism.client.sound.SoundHandler;
import mekanism.common.Mekanism;
import mekanism.common.base.IModModule;
import mekanism.common.lib.radiation.ClientRadiation;
import mekanism.common.lib.security.SecurityData;
import mekanism.common.lib.transmitter.TransmitterNetworkRegistry;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_server.PacketKey;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.util.MekanismUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import mekanism.port.api.distmarker.Dist;
import mekanism.port.fml.common.EventBusSubscriber;
import mekanism.port.fml.common.Mod;
import mekanism.port.neo.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

@Mod(value = Mekanism.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Mekanism.MODID, value = Dist.CLIENT)
public class MekanismClient {

    public static final Map<UUID, SecurityData> clientSecurityMap = new Object2ObjectOpenHashMap<>();
    public static final Map<UUID, String> clientUUIDMap = new Object2ObjectOpenHashMap<>();
    private static boolean isConnected;

    public static void updateKey(KeyMapping key, int type) {
        updateKey(key.isDown(), type);
    }

    public static void updateKey(boolean pressed, int type) {
        if (Minecraft.getInstance().player != null) {
            UUID playerUUID = Minecraft.getInstance().player.getUUID();
            boolean down = Minecraft.getInstance().gui.screen() == null && pressed;
            if (down != Mekanism.keyMap.has(playerUUID, type)) {
                PacketUtils.sendToServer(new PacketKey(type, down));
                Mekanism.keyMap.update(playerUUID, type, down);
            }
        }
    }

    /// Reset things that aren't needed between levels or would leak
    public static void resetDimensionChange() {
        Mekanism.playerState.clear(true);
        Mekanism.activeVibrators.clear();
        ClientRadiation.resetClient();
        TransmitterNetworkRegistry.clearClientNetworks();

        for (IModModule module : Mekanism.modulesLoaded) {
            module.resetClientDimensionChanged();
        }
    }

    public static void reset() {
        clientSecurityMap.clear();
        clientUUIDMap.clear();
        RVTransferUtils.clearPendingTransfers();

        ClientTickHandler.reset();
        SoundHandler.radiationSoundMap.clear();
        MekanismRecipeType.clearCache();

        resetDimensionChange();

        for (IModModule module : Mekanism.modulesLoaded) {
            module.resetClient();
        }
    }

    public static void launchClient(Connection connection) {
        for (IModModule module : Mekanism.modulesLoaded) {
            module.launchClient(connection);
        }
    }

    @Nullable
    public static Level tryGetClientWorld() {
        return Minecraft.getInstance().level;
    }

    @Nullable
    public static Player tryGetClientPlayer() {
        return Minecraft.getInstance().player;
    }

    public static boolean tryGetAdvancedTooltips() {
        return Minecraft.getInstance().options.advancedItemTooltips;
    }

    public static String getModId(ItemStack stack) {
        return MekanismUtils.getModId(Objects.requireNonNull(Minecraft.getInstance().level, "No active Level").registryAccess(), stack);
    }

    public static String getModId(ItemResource item) {
        return getModId(item.toStack());
    }

    public static void onJoinServer(Connection connection) {
        if (!isConnected) {//Note: This should always be true when the event is fired
            isConnected = true;
            launchClient(connection);
        }
    }

    public static void onLeaveServer() {
        //Note: We check if the client has actually connected before handling this, as this event is also called when the client is setting up the server
        if (isConnected) {
            isConnected = false;
            reset();
        }
    }
}
