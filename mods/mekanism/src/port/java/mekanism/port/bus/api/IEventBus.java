package mekanism.port.bus.api;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.EventFactory;

/** Локальная шина мода. Источники событий мира и жизненного цикла — колбэки Fabric. */
public final class IEventBus {
    private record Listener(Class<?> type, boolean receiveCanceled, Consumer<Object> action) {
        void receive(Object event) {
            if (type.isInstance(event) && (receiveCanceled || !(event instanceof ICancellableEvent cancelable) || !cancelable.isCanceled())) {
                action.accept(event);
            }
        }
    }

    private final Set<Object> registered = new HashSet<>();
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
        addListener(priority, type, false, consumer);
    }

    private <E> void addListener(EventPriority priority, Class<E> type, boolean receiveCanceled, Consumer<E> consumer) {
        var listener = new Listener(type, receiveCanceled, value -> consumer.accept(type.cast(value)));
        listeners.register(phase(priority), listener::receive);
    }

    public synchronized void register(Object source) {
        if (registered.contains(source)) return;
        boolean isClass = source instanceof Class<?>;
        var owner = isClass ? (Class<?>) source : source.getClass();
        for (var method : owner.getDeclaredMethods()) {
            var subscription = method.getAnnotation(SubscribeEvent.class);
            if (subscription == null) continue;
            if (Modifier.isStatic(method.getModifiers()) != isClass) {
                throw new IllegalArgumentException("Expected " + (isClass ? "static" : "instance") + " handler: " + method);
            }
            if (method.getParameterCount() != 1 || !method.trySetAccessible()) {
                throw new IllegalArgumentException("Invalid handler " + method);
            }
            addListener(subscription.priority(), method.getParameterTypes()[0], subscription.receiveCanceled(), event -> {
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
        registered.add(source);
    }

    public <E> E post(E event) {
        listeners.invoker().accept(event);
        return event;
    }
}
