package mekanism.port.testframework;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jspecify.annotations.Nullable;

/** Позиции, палитра и NBT тестовых блоков в формате ванильной структуры. */
public final class StructureTemplateBuilder {
    private record Entry(BlockState state, @Nullable CompoundTag tag) {}
    private final Map<BlockPos, Entry> blocks = new LinkedHashMap<>();
    private final BlockPos size;

    private StructureTemplateBuilder(int x, int y, int z) {
        size = new BlockPos(x, y, z);
    }

    public static StructureTemplateBuilder withSize(int x, int y, int z) {
        return new StructureTemplateBuilder(x, y, z);
    }

    public static Supplier<StructureTemplate> lazy(int x, int y, int z, Consumer<StructureTemplateBuilder> setup) {
        return () -> {
            var builder = withSize(x, y, z);
            setup.accept(builder);
            return builder.build();
        };
    }

    public StructureTemplateBuilder set(int x, int y, int z, BlockState state) {
        return set(x, y, z, state, null);
    }

    public StructureTemplateBuilder set(int x, int y, int z, BlockState state, @Nullable CompoundTag nbt) {
        if (x < 0 || y < 0 || z < 0 || x >= size.getX() || y >= size.getY() || z >= size.getZ()) {
            throw new IllegalArgumentException("Block outside " + size + " at " + new BlockPos(x, y, z));
        }
        blocks.put(new BlockPos(x, y, z), new Entry(state, nbt));
        return this;
    }

    public StructureTemplateBuilder fill(int x, int y, int z, int endX, int endY, int endZ, BlockState state) {
        for (var pos : BlockPos.betweenClosed(new BlockPos(x, y, z), new BlockPos(endX, endY, endZ))) {
            set(pos.getX(), pos.getY(), pos.getZ(), state);
        }
        return this;
    }

    private static ListTag coordinates(BlockPos pos) {
        var list = new ListTag();
        list.add(IntTag.valueOf(pos.getX()));
        list.add(IntTag.valueOf(pos.getY()));
        list.add(IntTag.valueOf(pos.getZ()));
        return list;
    }

    public StructureTemplate build() {
        var root = new CompoundTag();
        var palette = new ListTag();
        var entries = new ListTag();
        Map<BlockState, Integer> indexes = new LinkedHashMap<>();
        blocks.forEach((pos, block) -> {
            var data = new CompoundTag();
            data.put("pos", coordinates(pos));
            data.putInt("state", indexes.computeIfAbsent(block.state(), state -> {
                palette.add(NbtUtils.writeBlockState(state));
                return palette.size() - 1;
            }));
            if (block.tag() != null) data.put("nbt", block.tag().copy());
            entries.add(data);
        });
        root.put("size", coordinates(size));
        root.put("palette", palette);
        root.put("blocks", entries);
        root.put("entities", new ListTag());
        var structure = new StructureTemplate();
        structure.load(BuiltInRegistries.BLOCK, root);
        return structure;
    }
}
