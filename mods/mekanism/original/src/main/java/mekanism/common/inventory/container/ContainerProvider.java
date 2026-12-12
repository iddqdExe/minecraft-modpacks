package mekanism.common.inventory.container;

import mekanism.api.text.ILangEntry;
import mekanism.port.neo.common.util.FriendlyByteBufUtil;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import org.jspecify.annotations.Nullable;

public class ContainerProvider implements ExtendedMenuProvider<byte[]> {

    @Nullable
    private final ClientSideData clientSideData;
    private final boolean resetMousePosition;
    private final MenuConstructor provider;
    private final Component displayName;

    public ContainerProvider(ILangEntry translationHelper, MenuConstructor provider) {
        this(translationHelper.translate(), provider, true, null);
    }

    public ContainerProvider(Component displayName, MenuConstructor provider, boolean resetMousePosition, @Nullable ClientSideData clientSideData) {
        this.displayName = displayName;
        this.provider = provider;
        this.resetMousePosition = resetMousePosition;
        this.clientSideData = clientSideData;
    }

    @Override
    public boolean shouldCloseCurrentScreen() {
        return resetMousePosition;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inv, Player player) {
        return provider.createMenu(containerId, inv, player);
    }

    @Override
    public Component getDisplayName() {
        return displayName;
    }

    @Override
    public byte[] getScreenOpeningData(ServerPlayer player) {
        // Fabric назначает новое меню игроку до запроса данных открытия.
        return FriendlyByteBufUtil.writeCustomData(buffer -> writeClientSideData(player, player.containerMenu, buffer), player.registryAccess());
    }

    public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        if (clientSideData != null) {
            clientSideData.writeData(player, menu, buffer);
        }
    }

    @FunctionalInterface
    public interface ClientSideData {

        void writeData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer);
    }
}
