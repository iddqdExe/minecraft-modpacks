package mekanism.port.neo.event;

import java.util.List;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public interface RegisterCauldronInteractionEvent {
    final class Interaction implements RegisterCauldronInteractionEvent {
        public void registerToAll(TagKey<Item> tag, CauldronInteraction interaction) {
            for (var dispatcher : List.of(CauldronInteractions.EMPTY, CauldronInteractions.WATER,
                    CauldronInteractions.LAVA, CauldronInteractions.POWDER_SNOW)) {
                dispatcher.put(tag, interaction);
            }
        }
    }
}
