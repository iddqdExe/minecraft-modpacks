package mekanism.port.bus.api;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventBusTest {
    private static class Action implements ICancellableEvent {
        private boolean canceled;
        public boolean isCanceled() { return canceled; }
        public void setCanceled(boolean value) { canceled = value; }
    }

    private static class Subscriber {
        final List<String> calls = new ArrayList<>();
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        void cancel(Action action) {
            calls.add("cancel");
            action.setCanceled(true);
        }
        @SubscribeEvent(receiveCanceled = true, priority = EventPriority.LOWEST)
        void observer(Action action) { calls.add("observe"); }
    }

    @Test
    void skipsCanceledEventsExceptExplicitSubscribers() {
        var bus = new IEventBus();
        var subscriber = new Subscriber();
        bus.register(subscriber);
        bus.addListener(Action.class, action -> fail("Вызван обработчик отменённого события"));
        assertTrue(bus.post(new Action()).isCanceled());
        assertEquals(List.of("cancel", "observe"), subscriber.calls);
    }

    @Test
    void registersEachSubscriberOncePerBus() {
        var bus = new IEventBus();
        var other = new IEventBus();
        var subscriber = new Subscriber();
        bus.register(subscriber);
        bus.register(subscriber);
        other.register(subscriber);
        bus.post(new Action());
        assertEquals(List.of("cancel", "observe"), subscriber.calls);
        other.post(new Action());
        assertEquals(List.of("cancel", "observe", "cancel", "observe"), subscriber.calls);
    }

    @Test
    void rejectsInstanceHandlerRegisteredByClassAndViceVersa() {
        class StaticListener {
            @SubscribeEvent static void test(Action action) {}
        }
        var bus = new IEventBus();
        assertThrows(IllegalArgumentException.class, () -> bus.register(Subscriber.class));
        assertThrows(IllegalArgumentException.class, () -> bus.register(new StaticListener()));
    }
}
