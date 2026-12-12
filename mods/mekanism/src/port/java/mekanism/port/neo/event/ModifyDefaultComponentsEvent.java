package mekanism.port.neo.event;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;

public record ModifyDefaultComponentsEvent(DefaultItemComponentEvents.ModifyContext context) {
    public static void register(Consumer<ModifyDefaultComponentsEvent> listener) {
        DefaultItemComponentEvents.MODIFY.register(context -> listener.accept(new ModifyDefaultComponentsEvent(context)));
    }

    public void modify(Holder<Item> item, DefaultItemComponentEvents.ModifyConsumer consumer) {
        context.modify(item.value(), consumer);
    }
}
