package owmii.powah.lib.menu;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;

/**
 * Меню с данными открытия: замена IMenuTypeExtension.create и ServerPlayer#openMenu(provider, buf -> ...) из NeoForge.
 */
public final class PowahMenus {
    private PowahMenus() {
    }

    @FunctionalInterface
    public interface BufFactory<T extends AbstractContainerMenu> {
        T create(int id, Inventory inventory, FriendlyByteBuf buffer);
    }

    public static <T extends AbstractContainerMenu> ExtendedMenuType<T, MenuOpenData> create(BufFactory<T> factory) {
        return new ExtendedMenuType<>((id, inventory, data) -> factory.create(id, inventory, data.reader()), MenuOpenData.STREAM_CODEC);
    }

    public static void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
        var data = MenuOpenData.write(extraData);
        player.openMenu(new ExtendedMenuProvider<MenuOpenData>() {
            @Override
            public MenuOpenData getScreenOpeningData(ServerPlayer serverPlayer) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return provider.createMenu(id, inventory, player);
            }
        });
    }
}
