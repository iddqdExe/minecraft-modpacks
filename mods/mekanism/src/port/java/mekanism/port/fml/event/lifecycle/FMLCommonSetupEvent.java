package mekanism.port.fml.event.lifecycle;

import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;
import mekanism.port.fml.event.IModBusEvent;

public final class FMLCommonSetupEvent implements IModBusEvent {
    private final ArrayDeque<Runnable> tasks = new ArrayDeque<>();
    public CompletableFuture<Void> enqueueWork(Runnable task) {
        var result = new CompletableFuture<Void>();
        tasks.add(() -> {
            try {
                task.run();
                result.complete(null);
            } catch (RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        return result;
    }
    public void runTasks() {
        while (!tasks.isEmpty()) tasks.remove().run();
    }
}
