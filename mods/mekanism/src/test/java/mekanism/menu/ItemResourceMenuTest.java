package mekanism.menu;

import io.netty.buffer.Unpooled;
import java.util.List;
import mekanism.TestBootstrap;
import mekanism.common.network.to_client.container.PacketUpdateContainer;
import mekanism.common.network.to_client.container.property.resource.ItemResourcePropertyData;
import mekanism.port.neo.transfer.item.ItemResource;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemResourceMenuTest {
    @Test
    void emptyStockSlotsSurviveInitialMenuSync() {
        TestBootstrap.init();
        var access = new RegistryAccess.ImmutableRegistryAccess(List.of(BuiltInRegistries.ITEM));
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            var coal = ItemResource.of(Items.COAL);
            var update = new PacketUpdateContainer((short) 42, List.of(
                    new ItemResourcePropertyData((short) 20, ItemResource.EMPTY),
                    new ItemResourcePropertyData((short) 21, coal),
                    new ItemResourcePropertyData((short) 22, ItemResource.EMPTY)));
            PacketUpdateContainer.STREAM_CODEC.encode(buf, update);
            var copy = PacketUpdateContainer.STREAM_CODEC.decode(buf);
            assertFalse(buf.isReadable());
            assertEquals(update.windowId(), copy.windowId());
            assertEquals(3, copy.data().size());
            for (int i = 0; i < 3; i++) {
                var property = assertInstanceOf(ItemResourcePropertyData.class, copy.data().get(i));
                assertEquals(20 + i, property.getProperty());
                assertEquals(i == 1 ? coal : ItemResource.EMPTY, property.getValue());
            }
        } finally {
            buf.release();
        }
    }
}
