package mekanism.menu;

import io.netty.buffer.Unpooled;
import mekanism.TestBootstrap;
import mekanism.common.inventory.container.TileContainerProvider;
import mekanism.common.network.to_client.container.property.LongPropertyData;
import mekanism.port.neo.common.util.FriendlyByteBufUtil;
import mekanism.port.neo.network.IContainerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfuserMenuTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void openPacketCapturesPositionAndConsumesExactlyEightBytes() {
        var pos = new BlockPos.MutableBlockPos(-12, -63, 24_000_000);
        var original = pos.immutable();
        var open = FriendlyByteBufUtil.writeCustomData(buf -> TileContainerProvider.TILE_DATA.encode(buf, pos), RegistryAccess.EMPTY);
        pos.set(0, 0, 0);
        assertEquals(Long.BYTES, open.length);
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            IContainerFactory.OPENING_DATA.encode(buf, open);
            var decoded = IContainerFactory.OPENING_DATA.decode(buf);
            assertFalse(buf.isReadable());
            assertArrayEquals(open, decoded);
            buf.clear().writeBytes(decoded);
            assertEquals(Long.BYTES, buf.readableBytes());
            assertEquals(original, TileContainerProvider.TILE_DATA.decode(buf));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void truncatedPositionIsRejected() {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer().writeInt(42), RegistryAccess.EMPTY);
        try {
            assertThrows(IndexOutOfBoundsException.class, () -> TileContainerProvider.TILE_DATA.decode(buf));
        } finally {
            buf.release();
        }
    }

    @Test
    void energySurvivesSignExtensionOfIndividualDataSlots() {
        // У оригинала ID свойства — short, объём энергии передаётся целым VarLong.
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            for (long amount : new long[]{0L, 1_000L, 32_768L, 65_535L, 65_536L, 0x8000_ffffL, 0xfedc_ba98_7654L, Long.MAX_VALUE}) {
                short property = (short) 0xfedc;
                LongPropertyData.STREAM_CODEC.encode(buf, new LongPropertyData(property, amount));
                var copy = LongPropertyData.STREAM_CODEC.decode(buf);
                assertFalse(buf.isReadable());
                assertEquals(property, copy.getProperty());
                LongPropertyData.STREAM_CODEC.encode(buf, copy);
                assertEquals(property, buf.readShort());
                assertEquals(amount, buf.readVarLong());
                assertFalse(buf.isReadable());
            }
        } finally {
            buf.release();
        }
    }
}
