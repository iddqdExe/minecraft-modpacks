package mekanism.port.neo.transfer.resource;

import net.minecraft.core.TypedInstance;

/** Ресурс с идентификатором в реестре. Проверки ключа и тега делегированы ванильному TypedInstance. */
public interface RegisteredResource<T> extends TypedInstance<T>, Resource {
    T value();
}
