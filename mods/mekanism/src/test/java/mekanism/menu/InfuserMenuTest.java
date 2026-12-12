package mekanism.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import mekanism.TestBootstrap;
import mekanism.menu.InfuserMenu.OpenData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class InfuserMenuTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void openPacketCapturesPositionAndConsumesExactlyEightBytes() {
        var pos = new BlockPos.MutableBlockPos(-12, -63, 24_000_000);
        var original = pos.immutable();
        var open = new OpenData(pos);
        pos.set(0, 0, 0);
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            OpenData.STREAM_CODEC.encode(buf, open);
            assertEquals(Long.BYTES, buf.readableBytes());
            assertEquals(original, OpenData.STREAM_CODEC.decode(buf).pos());
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void truncatedPositionIsRejected() {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer().writeInt(42), RegistryAccess.EMPTY);
        try {
            assertThrows(IndexOutOfBoundsException.class, () -> OpenData.STREAM_CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }

    @Test
    void energySurvivesSignExtensionOfIndividualDataSlots() {
        for (long amount : new long[]{0L, 1_000L, 32_768L, 65_535L, 65_536L, 0x8000_ffffL, 0xfedc_ba98_7654L}) {
            assertEquals(amount, InfuserMenu.joinEnergy((short) amount, (short) (amount >> 16), (short) (amount >> 32)));
        }
    }
}
