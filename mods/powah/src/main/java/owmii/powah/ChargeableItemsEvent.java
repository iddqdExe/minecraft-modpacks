package owmii.powah;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.world.entity.player.Player;

/**
 * Fired when gathering items to charge in a player.
 * You can add stacks to the list to make them chargeable by Powah.
 * В Fabric-порте — событие Fabric API ({@link #EVENT}) вместо шины NeoForge; источники — ContainerItemContext.
 */
public class ChargeableItemsEvent {
    public static final Event<Listener> EVENT = EventFactory.createArrayBacked(Listener.class, listeners -> event -> {
        for (var listener : listeners) {
            listener.gather(event);
        }
    });

    private final Player player;
    private final List<Stream<ContainerItemContext>> sources = new ArrayList<>();

    public ChargeableItemsEvent(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    public List<Stream<ContainerItemContext>> getSources() {
        return sources;
    }

    @FunctionalInterface
    public interface Listener {
        void gather(ChargeableItemsEvent event);
    }
}
