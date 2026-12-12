package mekanism.port.recipe;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.concurrent.atomic.AtomicReference;
import mekanism.TestBootstrap;
import mekanism.port.neo.common.util.FriendlyByteBufUtil;
import mekanism.port.neo.network.IContainerFactory;
import mekanism.port.neo.network.configuration.ProtocolVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MenuNetworkPortTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void openingDataKeepsPositionBeforeAdditionalMenuFields() {
        var pos = new BlockPos(-32, 63, 23);
        var original = new AtomicReference<RegistryFriendlyByteBuf>();
        var data = FriendlyByteBufUtil.writeCustomData(buffer -> {
            original.set(buffer);
            BlockPos.STREAM_CODEC.encode(buffer, pos);
            buffer.writeVarLong(40_000L);
        }, RegistryAccess.EMPTY);
        assertEquals(0, original.get().refCnt());
        var packet = Unpooled.buffer();
        try {
            IContainerFactory.OPENING_DATA.encode(packet, data);
            var decoded = IContainerFactory.OPENING_DATA.decode(packet);
            assertFalse(packet.isReadable());
            assertArrayEquals(data, decoded);
            var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(decoded), RegistryAccess.EMPTY);
            try {
                assertEquals(pos, BlockPos.STREAM_CODEC.decode(buffer));
                assertEquals(40_000L, buffer.readVarLong());
                assertFalse(buffer.isReadable());
            } finally {
                buffer.release();
            }
        } finally {
            packet.release();
        }
    }

    @Test
    void failedWriteReleasesBufferAndOverlongOpeningsAreRejected() {
        var original = new AtomicReference<RegistryFriendlyByteBuf>();
        assertThrows(IllegalStateException.class, () -> FriendlyByteBufUtil.writeCustomData(buffer -> {
            original.set(buffer);
            throw new IllegalStateException("Writer failed");
        }, RegistryAccess.EMPTY));
        assertEquals(0, original.get().refCnt());
        var input = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            input.writeVarInt((1 << 20) + 1);
            assertThrows(DecoderException.class, () -> IContainerFactory.OPENING_DATA.decode(input));
        } finally {
            input.release();
        }
    }

    @Test
    void configurationVersionPreservesAllThreeComponents() {
        var version = new ProtocolVersion("10.8.0");
        var packet = Unpooled.buffer();
        try {
            ProtocolVersion.CODEC.encode(packet, version);
            assertEquals(version, ProtocolVersion.CODEC.decode(packet));
            assertFalse(packet.isReadable());
            assertNotEquals(version, new ProtocolVersion("10.8.1"));
        } finally {
            packet.release();
        }
    }
}
