package mekanism.api.chemical;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/** Неизменяемый снимок бака или выхода рецепта. Пустое содержимое разрешено лишь для OPTIONAL_*. */
public record ChemicalStack(ChemicalResource resource, int amount) {
    public static final ChemicalStack EMPTY = new ChemicalStack(ChemicalResource.EMPTY, 0);
    public static final Codec<ChemicalStack> CODEC = RecordCodecBuilder.create(builder -> builder.group(
            ChemicalResource.CODEC.fieldOf("id").forGetter(ChemicalStack::resource),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(ChemicalStack::amount)
    ).apply(builder, ChemicalStack::new));
    public static final Codec<ChemicalStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC)
            .xmap(value -> value.orElse(EMPTY), stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalStack> OPTIONAL_STREAM_CODEC = streamCodec(true);
    public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalStack> STREAM_CODEC = streamCodec(false);

    public ChemicalStack {
        if (amount < 0 || resource.isEmpty() != (amount == 0)) {
            throw new IllegalArgumentException("Invalid chemical amount for " + resource.id() + ": " + amount);
        }
    }

    public boolean isEmpty() {
        return amount == 0;
    }

    private static StreamCodec<RegistryFriendlyByteBuf, ChemicalStack> streamCodec(boolean optional) {
        return new StreamCodec<>() {
            @Override
            public ChemicalStack decode(RegistryFriendlyByteBuf buffer) {
                int amount = buffer.readVarInt();
                if (optional && amount == 0) return EMPTY;
                if (amount <= 0) throw new DecoderException("Invalid chemical amount");
                ChemicalResource resource = ChemicalResource.STREAM_CODEC.decode(buffer);
                if (resource.isEmpty()) throw new DecoderException("Empty chemical with positive amount");
                return new ChemicalStack(resource, amount);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buffer, ChemicalStack stack) {
                if (!optional && stack.isEmpty()) throw new EncoderException("Empty chemical stack");
                buffer.writeVarInt(stack.amount);
                if (!stack.isEmpty()) ChemicalResource.STREAM_CODEC.encode(buffer, stack.resource);
            }
        };
    }
}
