package com.aetherteam.aetherii.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.aetherteam.aetherii.entity.monster.dungeon.boss.Slider;
import com.aetherteam.aetherii.item.miscellaneous.bucket.SkyrootBucketItem;
import com.aetherteam.nitrogen.data.resources.builders.NitrogenPlacedFeatureBuilders;
import com.aetherteam.nitrogen.recipe.BlockStateIngredient;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.aetherteam.aetherii.item.AetherIIItems.*;

public class InteractionGameTests {
    public static int slabChecks;
    public static BlockPos placedAt;

    @GameTest
    public void ingredientFormsAndWire(GameTestHelper h) {
        var ops = JsonOps.INSTANCE;
        var codec = BlockStateIngredient.CODEC;
        var strict = BlockStateIngredient.CODEC_NONEMPTY;
        var empty = JsonParser.parseString("[]");
        h.assertTrue(strict.parse(ops, empty).isError() && strict.encodeStart(ops, BlockStateIngredient.EMPTY).isError(), "Пустой список");
        h.assertTrue(codec.parse(ops, empty).getOrThrow().isEmpty() && BlockStateIngredient.of(Blocks.AIR).isEmpty(), "Пустой ингредиент");
        var json = JsonParser.parseString("""
                [{"block":"minecraft:lever","properties":{"powered":"true"}},
                 {"tag":"minecraft:logs"},{"block":"minecraft:oak_log"}]
                """);
        var choice = strict.parse(ops, json).getOrThrow();
        var lever = Blocks.LEVER.defaultBlockState();
        h.assertTrue(choice.test(lever.cycle(BlockStateProperties.POWERED)) && !choice.test(lever), "Свойства");
        var tag = BlockStateIngredient.of(net.minecraft.tags.BlockTags.LOGS);
        h.assertTrue(choice.getPairs().length == tag.getPairs().length + 1, "Повтор в теге");
        h.assertTrue(codec.encodeStart(ops, tag).getOrThrow().isJsonObject(), "Одиночное значение");
        h.assertTrue(codec.encodeStart(ops, choice).getOrThrow().equals(json), "Форма списка");
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        try {
            var wire = BlockStateIngredient.CONTENTS_STREAM_CODEC;
            wire.encode(buf, choice);
            var copy = wire.decode(buf);
            h.assertTrue(!buf.isReadable() && java.util.Arrays.equals(choice.getPairs(), copy.getPairs()), "Сетевые пары");
            h.assertTrue(copy.test(Blocks.OAK_LOG.defaultBlockState()) && !copy.test(lever), "Фильтр после передачи");
        } finally {
            buf.release();
        }
        h.succeed();
    }

    @GameTest
    public void placementOrder(GameTestHelper h) {
        var attempts = CountPlacement.of(5);
        var trees = NitrogenPlacedFeatureBuilders.treePlacement(attempts);
        h.assertTrue(trees.size() == 4 && trees.get(0) == attempts && trees.get(1) instanceof SurfaceWaterDepthFilter
                && trees.get(2) == PlacementUtils.HEIGHTMAP_OCEAN_FLOOR && trees.get(3) instanceof BiomeFilter, "Деревья");
        var height = PlacementUtils.HEIGHTMAP_OCEAN_FLOOR;
        var ore = NitrogenPlacedFeatureBuilders.commonOrePlacement(7, height);
        h.assertTrue(ore.size() == 4 && ore.get(0) instanceof CountPlacement && ore.get(1) instanceof InSquarePlacement
                && ore.get(2) == height && ore.get(3) instanceof BiomeFilter, "Руда");
        h.succeed();
    }

    @GameTest
    public void skyrootBucket(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.inMode(h, GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        var pos = h.absolutePos(new BlockPos(3, 2, 3));
        player.setPos(Vec3.atCenterOf(pos.above()));
        player.setXRot(90);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        var empty = SKYROOT_BUCKET.getDefaultInstance();
        player.setItemInHand(hand, empty);
        h.assertTrue(SKYROOT_BUCKET.use(level, player, hand) == InteractionResult.FAIL
                && level.getBlockState(pos).is(Blocks.LAVA), "Забрали лаву");
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        var filled = (InteractionResult.Success) SKYROOT_BUCKET.use(level, player, hand);
        h.assertTrue(level.isEmptyBlock(pos) && filled.heldItemTransformedTo().is(SKYROOT_WATER_BUCKET), "Набор воды");
        player.setItemInHand(hand, filled.heldItemTransformedTo());
        var poured = (InteractionResult.Success) SKYROOT_WATER_BUCKET.use(level, player, hand);
        h.assertTrue(level.getBlockState(pos).is(Blocks.WATER) && poured.heldItemTransformedTo().is(SKYROOT_BUCKET), "Пустая тара");
        player.setItemInHand(hand, Items.BUCKET.getDefaultInstance());
        var vanilla = (InteractionResult.Success) Items.BUCKET.use(level, player, hand);
        h.assertTrue(vanilla.heldItemTransformedTo().is(Items.WATER_BUCKET), "Затронуто железное ведро");
        level.setBlockAndUpdate(pos, Blocks.OAK_SLAB.defaultBlockState());
        player.setItemInHand(hand, SKYROOT_WATER_BUCKET.getDefaultInstance());
        slabChecks = 0;
        placedAt = null;
        var pouredSlab = (InteractionResult.Success) SKYROOT_WATER_BUCKET.use(level, player, hand);
        int pourChecks = slabChecks;
        h.assertTrue(pos.equals(placedAt) && level.getBlockState(pos).getValue(BlockStateProperties.WATERLOGGED)
                && pouredSlab.heldItemTransformedTo().is(SKYROOT_BUCKET), "Заливка плиты");
        player.setItemInHand(hand, pouredSlab.heldItemTransformedTo());
        slabChecks = 0;
        var fromSlab = (InteractionResult.Success) SKYROOT_BUCKET.use(level, player, hand);
        h.assertTrue(!level.getBlockState(pos).getValue(BlockStateProperties.WATERLOGGED)
                && fromSlab.heldItemTransformedTo().is(SKYROOT_WATER_BUCKET), "Забор воды из плиты");
        h.assertTrue(pourChecks == 1 && slabChecks == 0,
                "Вызовы canPlaceLiquid при заливке " + pourChecks + ", при наборе " + slabChecks);
        var fullSlab = Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE);
        level.setBlockAndUpdate(pos, fullSlab);
        player.setItemInHand(hand, fromSlab.heldItemTransformedTo());
        slabChecks = 0;
        placedAt = null;
        var beside = (InteractionResult.Success) SKYROOT_WATER_BUCKET.use(level, player, hand);
        h.assertTrue(slabChecks == 1 && level.getBlockState(pos) == fullSlab && level.getBlockState(pos.above()).is(Blocks.WATER)
                && beside.heldItemTransformedTo().is(SKYROOT_BUCKET), "Отказ плиты и выливание рядом");
        h.assertTrue(pos.above().equals(placedAt), "Критерий установки " + placedAt + " вместо " + pos.above());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.POWDER_SNOW.defaultBlockState());
        player.setItemInHand(hand, SKYROOT_BUCKET.getDefaultInstance());
        var snow = (InteractionResult.Success) SKYROOT_BUCKET.use(level, player, hand);
        h.assertTrue(level.isEmptyBlock(pos) && snow.heldItemTransformedTo().is(SKYROOT_POWDER_SNOW_BUCKET),
                "Набор рыхлого снега");
        var creative = TestPlayers.inMode(h, GameType.CREATIVE);
        var stack = SKYROOT_WATER_BUCKET.getDefaultInstance();
        h.assertTrue(SkyrootBucketItem.getEmptySuccessItem(stack, creative) == stack, "Творческий режим");
        h.succeed();
    }

    @GameTest(maxTicks = 240)
    public void sliderSpawn(GameTestHelper h) {
        var local = h.absolutePos(new BlockPos(2, 1, 2));
        // Координаты структур GameTest случайны. Отдельная площадка гарантирует обе отрицательные оси.
        var negative = new BlockPos(-1032, local.getY(), -1032);
        var chunk = ChunkPos.containing(negative);
        var level = h.getLevel();
        // Отдельный билет не зависит от очистки принудительно загруженных чанков между партиями.
        var ticket = new TicketType(0, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION
                | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
        level.getChunkSource().addTicketWithRadius(ticket, chunk, 2);
        // На холодном старте дальний чанк может загружаться дольше стандартных 20 тиков GameTest.
        level.getChunkAt(negative);
        h.onEachTick(() -> {
            boolean ready = level.isPositionTickingWithEntitiesLoaded(chunk.pack())
                    && level.isPositionEntityTicking(negative);
            if (!ready && h.getTick() < 200) return;
            try {
                h.assertTrue(ready, "Не загружены сущности " + chunk
                        + ", ticking=" + level.isPositionTickingWithEntitiesLoaded(chunk.pack())
                        + ", entityTicking=" + level.isPositionEntityTicking(negative));
                for (var mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
                    var player = TestPlayers.inMode(h, mode);
                    sliderUse(h, player, local);
                    sliderUse(h, player, negative);
                }
                h.succeed();
            } finally {
                level.getChunkSource().removeTicketWithRadius(ticket, chunk, 2);
            }
        });
    }

    private static void sliderUse(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        var level = h.getLevel();
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, SLIDER_SPAWN_EGG.getDefaultInstance().copyWithCount(2));
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(0.8, 1, 0.2), Direction.UP, pos, false);
        var previous = level.getBlockState(pos);
        var area = new AABB(pos).inflate(4);
        player.setPos(Vec3.atCenterOf(pos.north(3)));
        var before = level.getEntitiesOfClass(Slider.class, area, Slider::isAlive);
        h.assertTrue(before.isEmpty(), "Занятая площадка " + pos + " " + before);
        level.setBlockAndUpdate(pos, Blocks.SPAWNER.defaultBlockState());
        SLIDER_SPAWN_EGG.useOn(new UseOnContext(player, hand, hit));
        var data = level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess());
        var entity = data.getCompound("SpawnData").orElseThrow().getCompound("entity").orElseThrow();
        h.assertTrue(entity.getString("id").orElseThrow().equals("aether_ii:slider"), "Тип в спавнере " + data);
        var immediate = level.getEntitiesOfClass(Slider.class, area, Slider::isAlive);
        h.assertTrue(player.getItemInHand(hand).getCount() == 1 && immediate.isEmpty(),
                "Яйцо в спавнере " + pos + ", " + player.gameMode() + ", осталось "
                        + player.getItemInHand(hand) + ", появились " + immediate);
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        SLIDER_SPAWN_EGG.useOn(new UseOnContext(player, hand, hit));
        var sliders = level.getEntitiesOfClass(Slider.class, area, Slider::isAlive);
        h.assertTrue(player.getItemInHand(hand).isEmpty() && sliders.size() == 1,
                pos + ", осталось " + player.getItemInHand(hand) + ", появилось " + sliders.size());
        var slider = sliders.getFirst();
        h.assertTrue(slider.getX() == pos.getX() + 1 && slider.getZ() == pos.getZ(), "Центр " + slider.position());
        slider.discard();
        level.setBlockAndUpdate(pos, previous);
    }
}
