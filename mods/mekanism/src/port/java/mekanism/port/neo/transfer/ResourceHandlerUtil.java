package mekanism.port.neo.transfer;

import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;
import mekanism.port.neo.transfer.resource.Resource;
import mekanism.port.neo.transfer.resource.ResourceStack;
import mekanism.port.neo.transfer.transaction.Transaction;
import mekanism.port.neo.transfer.transaction.TransactionContext;

/** Вспомогательные операции над хранилищами. */
public final class ResourceHandlerUtil {
    private ResourceHandlerUtil() {
    }

    public static boolean isEmpty(Resource resource, int amount) {
        return resource.isEmpty() || amount <= 0;
    }

    public static boolean isEmpty(ResourceHandler<? extends Resource> handler) {
        for (int index = 0; index < handler.size(); index++) {
            if (!handler.getResource(index).isEmpty() && handler.getAmountAsLong(index) > 0) {
                return false;
            }
        }
        return true;
    }

    public static <T extends Resource> boolean contains(ResourceHandler<T> handler, T resource) {
        return indexOf(handler, resource) >= 0;
    }

    public static <T extends Resource> boolean isFull(ResourceHandler<T> handler) {
        for (int index = 0; index < handler.size(); index++) {
            if (handler.getAmountAsLong(index) < handler.getCapacityAsLong(index, handler.getResource(index))) {
                return false;
            }
        }
        return true;
    }

    /** Сначала дополняем совместимые стопки, оставшееся отправляем в пустые слоты. */
    public static <T extends Resource> int insertStacking(ResourceHandler<T> handler, T resource, int amount,
                                                          TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int inserted = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int index = 0; index < handler.size() && inserted < amount; index++) {
                T current = handler.getResource(index);
                if (pass == 0 ? current.equals(resource) : current.isEmpty()) {
                    inserted += handler.insert(index, resource, amount - inserted, transaction);
                }
            }
        }
        return inserted;
    }

    public static <T extends Resource> @Nullable ResourceStack<T> extractFirst(ResourceHandler<T> handler, Predicate<T> filter,
                                                                                int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        for (int index = 0; index < handler.size() && amount > 0; index++) {
            T resource = handler.getResource(index);
            if (!resource.isEmpty() && handler.getAmountAsLong(index) > 0 && filter.test(resource)) {
                int extracted = handler.extract(resource, amount, transaction);
                if (extracted > 0) return new ResourceStack<>(resource, extracted);
            }
        }
        return null;
    }

    /** Контейнер может выдавать только целые порции. Пробуем извлечь до int, затем откатываем. */
    public static <T extends Resource> @Nullable T findExtractableResource(ResourceHandler<T> handler, Predicate<T> filter,
                                                                          @Nullable TransactionContext parent) {
        try (var simulation = Transaction.open(parent)) {
            var found = extractFirst(handler, filter, Integer.MAX_VALUE, simulation);
            return found == null ? null : found.resource();
        }
    }

    public static <T extends Resource> int indexOf(ResourceHandler<T> handler, T resource) {
        for (int index = 0; index < handler.size(); index++) {
            if (handler.getResource(index).equals(resource)) {
                return index;
            }
        }
        return -1;
    }

    /**
     * Перемещает до {@code amount} первого ресурса из {@code from}, подходящего под фильтр и принимаемого {@code to}.
     * Возвращает перемещённое или null, если ничего не сдвинулось.
     */
    @Nullable
    public static <T extends Resource> ResourceStack<T> moveFirst(@Nullable ResourceHandler<T> from, @Nullable ResourceHandler<T> to,
                                                                  Predicate<T> filter, int amount, @Nullable TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (from == null || to == null || amount == 0) {
            return null;
        }
        for (int index = 0; index < from.size(); index++) {
            T resource = from.getResource(index);
            if (resource.isEmpty() || from.getAmountAsLong(index) <= 0 || !filter.test(resource)) {
                continue;
            }
            int moved = move(from, to, resource, amount, transaction);
            if (moved > 0) {
                return new ResourceStack<>(resource, moved);
            }
        }
        return null;
    }

    /** Перемещает до {@code amount} данного ресурса; извлечённое и вставленное всегда совпадают. */
    public static <T extends Resource> int move(ResourceHandler<T> from, ResourceHandler<T> to, T resource, int amount, @Nullable TransactionContext transaction) {
        int accepted;
        try (var probe = Transaction.open(transaction)) {
            int extracted = from.extract(resource, amount, probe);
            accepted = extracted == 0 ? 0 : to.insert(resource, extracted, probe);
        }
        if (accepted == 0) {
            return 0;
        }
        try (var tx = Transaction.open(transaction)) {
            int extracted = from.extract(resource, accepted, tx);
            int inserted = to.insert(resource, extracted, tx);
            if (extracted == inserted && inserted > 0) {
                tx.commit();
                return inserted;
            }
        }
        return 0;
    }
}
