package mekanism.port.bus.api;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.EventFactory;

/** Локальная шина мода. Источники событий мира и жизненного цикла — колбэки Fabric. */
public final class IEventBus {
    private record Listener(EventPriority priority, Class<?> type, Consumer<Object> action) {
        void receive(Object event) {
            if (type.isInstance(event)) action.accept(event);
        }
    }

    private final net.fabricmc.fabric.api.event.Event<Consumer<Object>> listeners;

    @SuppressWarnings({"rawtypes", "unchecked"})
    public IEventBus() {
        listeners = EventFactory.createArrayBacked((Class) Consumer.class,
                handlers -> (Consumer<Object>) value -> {
                    for (Object handler : handlers) ((Consumer<Object>) handler).accept(value);
                });
        EventPriority previous = null;
        for (EventPriority priority : EventPriority.values()) {
            if (previous != null) listeners.addPhaseOrdering(phase(previous), phase(priority));
            previous = priority;
        }
    }

    private static net.minecraft.resources.Identifier phase(EventPriority priority) {
        return net.minecraft.resources.Identifier.fromNamespaceAndPath("mekanism",
                priority.name().toLowerCase(java.util.Locale.ROOT));
    }

    public <E> void addListener(Class<E> type, Consumer<E> consumer) {
        addListener(EventPriority.NORMAL, type, consumer);
    }

    public <E> void addListener(EventPriority priority, Class<E> type, Consumer<E> consumer) {
        var listener = new Listener(priority, type, value -> consumer.accept(type.cast(value)));
        listeners.register(phase(priority), listener::receive);
    }

    public void register(Object source) {
        boolean isClass = source instanceof Class<?>;
        var owner = isClass ? (Class<?>) source : source.getClass();
        for (var method : owner.getDeclaredMethods()) {
            var subscription = method.getAnnotation(SubscribeEvent.class);
            if (subscription == null || Modifier.isStatic(method.getModifiers()) != isClass) continue;
            if (method.getParameterCount() != 1 || !method.trySetAccessible()) {
                throw new IllegalArgumentException("Invalid handler " + method);
            }
            addListener(subscription.priority(), method.getParameterTypes()[0], event -> {
                try {
                    method.invoke(isClass ? null : source, event);
                } catch (InvocationTargetException e) {
                    if (e.getCause() instanceof RuntimeException runtime) throw runtime;
                    throw new IllegalStateException(method.toString(), e.getCause());
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(method.toString(), e);
                }
            });
        }
    }

    public <E> E post(E event) {
        listeners.invoker().accept(event);
        return event;
    }
}
