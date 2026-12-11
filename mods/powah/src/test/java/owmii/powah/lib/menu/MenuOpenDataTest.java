package owmii.powah.lib.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
import owmii.powah.test.TestBootstrap;

/**
 * Данные открытия меню: на сервере пишутся в FriendlyByteBuf, как в NeoForge-версии,
 * и едут клиенту одним массивом байт через ExtendedMenuType Fabric.
 */
class MenuOpenDataTest {
    static {
        TestBootstrap.init();
    }

    @Test
    void writtenDataIsReadBackInOrder() {
        var data = MenuOpenData.write(buf -> {
            buf.writeBlockPos(new BlockPos(1, -64, 300));
            buf.writeInt(4);
        });

        var buf = data.reader();

        assertEquals(new BlockPos(1, -64, 300), buf.readBlockPos());
        assertEquals(4, buf.readInt());
        assertFalse(buf.isReadable());
    }

    @Test
    void survivesNetworkCodec() {
        var data = MenuOpenData.write(buf -> buf.writeBlockPos(new BlockPos(7, 8, 9)));
        var net = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

        MenuOpenData.STREAM_CODEC.encode(net, data);
        var decoded = MenuOpenData.STREAM_CODEC.decode(net);

        assertEquals(new BlockPos(7, 8, 9), decoded.reader().readBlockPos());
    }

    @Test
    void eachReaderStartsFromBeginning() {
        var data = MenuOpenData.write(buf -> buf.writeInt(42));

        data.reader().readInt();

        assertEquals(42, data.reader().readInt());
    }
}
