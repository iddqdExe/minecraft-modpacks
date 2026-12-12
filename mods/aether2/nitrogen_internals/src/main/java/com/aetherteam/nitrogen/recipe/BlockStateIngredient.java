package com.aetherteam.nitrogen.recipe;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.network.codec.ByteBufCodecs;
import com.google.common.base.Suppliers;
import java.util.function.Supplier;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class BlockStateIngredient implements Predicate<BlockState> {
    private final List<Value> choices;
    private final Supplier<List<BlockPropertyPair>> resolved;

    public static final BlockStateIngredient EMPTY = new BlockStateIngredient(List.of());
    private static final Codec<List<Value>> OPTIONS = ExtraCodecs.compactListCodec(Value.CODEC);
    public static final Codec<BlockStateIngredient> CODEC = OPTIONS.xmap(BlockStateIngredient::new, i -> i.choices);
    public static final Codec<BlockStateIngredient> CODEC_NONEMPTY = ExtraCodecs.nonEmptyList(OPTIONS)
            .xmap(BlockStateIngredient::new, i -> i.choices);
    public static final StreamCodec<RegistryFriendlyByteBuf, BlockStateIngredient> CONTENTS_STREAM_CODEC =
            BlockPropertyPair.STREAM_CODEC.apply(ByteBufCodecs.list()).map(
                    pairs -> fromValues(pairs.stream().map(BlockStateValue::new)), i -> i.resolved.get());

    private BlockStateIngredient(List<? extends Value> choices) {
        this.choices = List.copyOf(choices);
        // Теги наполняются после чтения рецептов. Разворачиваем их только по первому запросу.
        resolved = Suppliers.memoize(() -> {
            var pairs = new LinkedHashSet<BlockPropertyPair>();
            this.choices.forEach(choice -> pairs.addAll(choice.getPairs()));
            return List.copyOf(pairs);
        });
    }

    public BlockStateIngredient(Value[] choices) {
        this(List.of(choices));
    }

    public BlockStateIngredient(Stream<? extends Value> choices) {
        this(choices.toList());
    }

    @Override
    public boolean test(BlockState candidate) {
        return resolved.get().stream().anyMatch(pair -> pair.matches(candidate));
    }

    public BlockPropertyPair[] getPairs() {
        return resolved.get().toArray(BlockPropertyPair[]::new);
    }

    public boolean isEmpty() {
        return choices.isEmpty();
    }

    public static BlockStateIngredient fromValues(Stream<? extends Value> values) {
        var list = values.toList();
        return list.isEmpty() ? EMPTY : new BlockStateIngredient(list);
    }

    public static BlockStateIngredient of() {
        return EMPTY;
    }

    public static BlockStateIngredient of(TagKey<Block> tag) {
        return new BlockStateIngredient(List.of(new TagValue(tag)));
    }

    public static BlockStateIngredient of(Block... blocks) {
        return ofBlock(Stream.of(blocks));
    }

    public static BlockStateIngredient of(BlockPropertyPair... pairs) {
        return ofBlockPropertyPair(Stream.of(pairs));
    }

    public static BlockStateIngredient ofBlock(Stream<Block> blocks) {
        return ofBlockPropertyPair(blocks.map(block -> new BlockPropertyPair(block, Optional.empty())));
    }

    public static BlockStateIngredient ofBlockPropertyPair(Stream<BlockPropertyPair> pairs) {
        return fromValues(pairs.filter(p -> !p.block().defaultBlockState().isAir()).map(BlockStateValue::new));
    }

    public interface Value {
        Codec<Value> CODEC = Codec.xor(BlockStateValue.CODEC, TagValue.CODEC)
                .xmap(choice -> choice.map(block -> block, tag -> tag),
                        value -> value instanceof TagValue tag ? Either.right(tag) : Either.left((BlockStateValue) value));

        Collection<BlockPropertyPair> getPairs();
    }

    public record BlockStateValue(Block block, Optional<HashSet<Property.Value<?>>> properties) implements Value {
        public static final MapCodec<BlockStateValue> MAP_CODEC =
                BlockPropertyPair.CODEC.xmap(BlockStateValue::new, BlockStateValue::pair);
        public static final Codec<BlockStateValue> CODEC = MAP_CODEC.codec();

        public BlockStateValue(Block block) {
            this(block, Optional.empty());
        }

        public BlockStateValue(BlockPropertyPair pair) {
            this(pair.block(), pair.properties());
        }

        private BlockPropertyPair pair() {
            return new BlockPropertyPair(block, properties);
        }

        public Collection<BlockPropertyPair> getPairs() {
            return List.of(pair());
        }
    }

    public record TagValue(TagKey<Block> tag) implements Value {
        public static final MapCodec<TagValue> MAP_CODEC = TagKey.codec(Registries.BLOCK).fieldOf("tag")
                .xmap(TagValue::new, TagValue::tag);
        public static final Codec<TagValue> CODEC = MAP_CODEC.codec();

        public Collection<BlockPropertyPair> getPairs() {
            var result = new ArrayList<BlockPropertyPair>();
            for (var entry : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                result.add(new BlockPropertyPair(entry.value(), Optional.empty()));
            }
            return result;
        }
    }
}
