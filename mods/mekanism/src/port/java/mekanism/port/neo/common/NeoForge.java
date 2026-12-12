package mekanism.port.neo.common;

import java.util.function.Consumer;
import mekanism.port.bus.api.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/** Только события, публикуемые самим модом. События игры подключаются через Fabric отдельно. */
public final class NeoForge {
    public static final Bus EVENT_BUS = new Bus();

    private NeoForge() {}

    @FunctionalInterface
    private interface Listener {
        void receive(Event event);
    }

    public static final class Bus {
        private final net.fabricmc.fabric.api.event.Event<Listener> listeners =
                EventFactory.createArrayBacked(Listener.class, handlers -> event -> {
                    for (Listener listener : handlers) listener.receive(event);
                });

        public <E extends Event> void addListener(Class<E> type, Consumer<E> consumer) {
            listeners.register(event -> {
                if (type.isInstance(event)) consumer.accept(type.cast(event));
            });
        }

        public <E extends Event> E post(E event) {
            listeners.invoker().receive(event);
            return event;
        }
    }
}
