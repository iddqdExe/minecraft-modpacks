package mekanism.api.chemical;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Идентичность вещества в текущем мире. EMPTY не удерживает ссылку на реестр прошлого мира. */
public final class ChemicalResource {
    public static final ChemicalResource EMPTY = new ChemicalResource(null);
    public static final Codec<ChemicalResource> CODEC = RegistryCodecs.holder(Chemical.KEY)
            .validate(holder -> holder.is(Chemical.EMPTY) ? DataResult.error(() -> "Empty chemical")
                    : DataResult.success(holder)).xmap(ChemicalResource::of, ChemicalResource::typeHolder);
    public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalResource> STREAM_CODEC =
            ByteBufCodecs.holderRegistry(Chemical.KEY).map(ChemicalResource::of, ChemicalResource::typeHolder);

    private final @Nullable Holder<Chemical> holder;

    private ChemicalResource(@Nullable Holder<Chemical> holder) {
        this.holder = holder;
    }

    public static ChemicalResource of(Holder<Chemical> holder) {
        if (holder.unwrapKey().isEmpty()) {
            throw new IllegalArgumentException("Unregistered chemical");
        }
        return holder.is(Chemical.EMPTY) ? EMPTY : new ChemicalResource(holder);
    }

    public static ChemicalResource of(RegistryAccess access, Identifier id) {
        return of(access.lookupOrThrow(Chemical.KEY).get(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown chemical " + id)));
    }

    public boolean isEmpty() {
        return holder == null;
    }

    public Holder<Chemical> typeHolder() {
        return Objects.requireNonNull(holder, "Empty chemical has no world-bound holder");
    }

    public Identifier id() {
        return holder == null ? Chemical.EMPTY.identifier() : holder.unwrapKey().orElseThrow().identifier();
    }

    public ChemicalStack toStack(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Negative chemical amount");
        return amount == 0 || isEmpty() ? ChemicalStack.EMPTY : new ChemicalStack(this, amount);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ChemicalResource resource && Objects.equals(holder, resource.holder);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(holder);
    }
}
