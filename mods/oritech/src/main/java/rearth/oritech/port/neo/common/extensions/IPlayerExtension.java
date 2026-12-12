package rearth.oritech.port.neo.common.extensions;

import java.util.OptionalInt;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Открытие меню с данными, как Player#openMenu(provider, …) NeoForge: в буфер открытия сначала пишет
 * {@link IMenuProviderExtension#writeClientSideData}, затем {@code extraData}. На клиенте ничего не делает.
 */
public final class IPlayerExtension {
    private IPlayerExtension() {
    }

    public static OptionalInt openMenu(Player player, MenuProvider provider, BlockPos pos) {
        return openMenu(player, provider, buf -> buf.writeBlockPos(pos));
    }

    public static OptionalInt openMenu(Player player, MenuProvider provider) {
        return openMenu(player, provider, (Consumer<RegistryFriendlyByteBuf>) null);
    }

    public static OptionalInt openMenu(Player player, MenuProvider provider, @Nullable Consumer<RegistryFriendlyByteBuf> extraData) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return OptionalInt.empty();
        }
        var created = new AbstractContainerMenu[1];
        return serverPlayer.openMenu(new ExtendedMenuProvider<MenuOpenData>() {
            // Fabric спрашивает данные при отправке пакета открытия, уже после createMenu
            @Override
            public MenuOpenData getScreenOpeningData(ServerPlayer target) {
                return MenuOpenData.write(target.registryAccess(), buf -> {
                    if (provider instanceof IMenuProviderExtension extension && created[0] != null) {
                        extension.writeClientSideData(created[0], buf);
                    }
                    if (extraData != null) {
                        extraData.accept(buf);
                    }
                });
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player menuPlayer) {
                created[0] = provider.createMenu(id, inventory, menuPlayer);
                return created[0];
            }
        });
    }
}
