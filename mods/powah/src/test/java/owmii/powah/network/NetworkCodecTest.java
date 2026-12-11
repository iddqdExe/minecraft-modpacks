package owmii.powah.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.netty.buffer.Unpooled;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;
import owmii.powah.lib.datamap.DataMapSyncPayload;
import owmii.powah.network.packet.InteractWithTankPacket;
import owmii.powah.network.packet.NextEnergyConfigPacket;
import owmii.powah.network.packet.NextRedstoneModePacket;
import owmii.powah.network.packet.SetChannelPacket;
import owmii.powah.network.packet.SwitchGenModePacket;
import owmii.powah.test.TestBootstrap;

/**
 * Пакеты Powah проходят настоящее кодирование только при подключении к другому серверу:
 * в одиночной игре и на хосте LAN соединение в памяти. Здесь кодеки гоняются через буфер явно.
 */
class NetworkCodecTest {
    static {
        TestBootstrap.init();
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        codec.encode(buf, value);
        var decoded = codec.decode(buf);
        assertFalse(buf.isReadable(), "codec left unread bytes");
        return decoded;
    }

    @Test
    void serverboundPacketsSurviveEncoding() {
        var pos = new BlockPos(-30_000_000, -64, 29_999_999);

        assertEquals(new InteractWithTankPacket(7, true), roundTrip(InteractWithTankPacket.STREAM_CODEC, new InteractWithTankPacket(7, true)));
        assertEquals(new NextEnergyConfigPacket(5, pos), roundTrip(NextEnergyConfigPacket.STREAM_CODEC, new NextEnergyConfigPacket(5, pos)));
        assertEquals(new NextRedstoneModePacket(pos), roundTrip(NextRedstoneModePacket.STREAM_CODEC, new NextRedstoneModePacket(pos)));
        assertEquals(new SetChannelPacket(pos, 11), roundTrip(SetChannelPacket.STREAM_CODEC, new SetChannelPacket(pos, 11)));
        assertEquals(new SwitchGenModePacket(pos), roundTrip(SwitchGenModePacket.STREAM_CODEC, new SwitchGenModePacket(pos)));
    }

    @Test
    void dataMapSyncPayloadSurvivesEncoding() {
        var heat = new CompoundTag();
        heat.putInt("minecraft:magma_block", 800);
        var list = new ListTag();
        list.add(IntTag.valueOf(1));
        var payload = new DataMapSyncPayload(Map.of(
                "minecraft:block|powah:heat_source", heat,
                "minecraft:fluid|powah:magmator_fuel", list));

        assertEquals(payload, roundTrip(DataMapSyncPayload.STREAM_CODEC, payload));
    }
}
