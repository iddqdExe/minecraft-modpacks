package mekanism.port.neo.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;
import mekanism.port.neo.common.util.ValueIOSerializable;
import mekanism.port.neo.server.ServerLifecycleHooks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;

/** Регистрация откладывается до bind, когда известен полный ключ из DeferredRegister. */
public final class AttachmentType<T> {
    private final Supplier<T> factory;
    private final Predicate<T> keep;
    private final AttachmentRegistry.Builder<T> builder;
    private net.fabricmc.fabric.api.attachment.v1.AttachmentType<T> attachment;

    private AttachmentType(Builder<T> definition) {
        factory = definition.factory;
        keep = definition.keep;
        builder = definition.builder;
    }

    public static <T> Builder<T> builder(Supplier<T> factory) { return new Builder<>(factory); }

    public static <T extends ValueIOSerializable> Builder<T> serializable(Supplier<T> factory) {
        var definition = builder(factory);
        definition.builder.persistent(valueCodec(factory, () ->
                Objects.requireNonNull(ServerLifecycleHooks.getCurrentServer(), "Сервер мира ещё не создан").registryAccess()));
        return definition;
    }

    static <T extends ValueIOSerializable> Codec<T> valueCodec(Supplier<T> factory, Supplier<HolderLookup.Provider> registries) {
        return CompoundTag.CODEC.flatXmap(tag -> {
            var problems = new ProblemReporter.Collector();
            T instance = factory.get();
            instance.deserialize(TagValueInput.create(problems, registries.get(), tag));
            return problems.isEmpty() ? DataResult.success(instance) : DataResult.error(problems::getReport);
        }, instance -> {
            var problems = new ProblemReporter.Collector();
            var out = TagValueOutput.createWithContext(problems, registries.get());
            instance.serialize(out);
            var result = out.buildResult();
            return problems.isEmpty() ? DataResult.success(result) : DataResult.error(problems::getReport);
        });
    }

    public void bind(Identifier id) {
        if (attachment != null) throw new IllegalStateException("Двойная регистрация " + id);
        attachment = builder.buildAndRegister(id);
    }

    public @Nullable T getExistingDataOrNull(AttachmentTarget target) {
        return target.getAttached(attachment);
    }

    public T getData(AttachmentTarget target) {
        var stored = getExistingDataOrNull(target);
        if (stored != null) return stored;
        T initial = factory.get();
        // Для изменяемых объектов мира сохраняем тот же экземпляр. Значения по умолчанию
        // у версии чанка и данных сущностей не должны попадать в NBT и копироваться при смене мира.
        if (keep.test(initial)) target.setAttached(attachment, initial);
        return initial;
    }

    public void setData(AttachmentTarget target, T value) {
        // Fabric отправляет изменение или удаление автоматически в setAttached/removeAttached.
        if (keep.test(value)) target.setAttached(attachment, value);
        else target.removeAttached(attachment);
    }

    public static final class Builder<T> {
        private final Supplier<T> factory;
        private final AttachmentRegistry.Builder<T> builder;
        private Predicate<T> keep = value -> true;

        private Builder(Supplier<T> factory) {
            this.factory = factory;
            builder = AttachmentRegistry.<T>builder().initializer(factory);
        }

        public Builder<T> serialize(MapCodec<T> codec, Predicate<T> keep) {
            this.keep = keep;
            builder.persistent(codec.codec());
            return this;
        }

        public Builder<T> sync(AttachmentSyncPredicate predicate, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
            builder.syncWith(codec, predicate);
            return this;
        }

        public AttachmentType<T> build() { return new AttachmentType<>(this); }
    }
}
