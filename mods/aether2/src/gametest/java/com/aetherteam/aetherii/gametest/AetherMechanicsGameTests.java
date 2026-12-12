package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.block.portal.AetherPortalBlock;
import com.aetherteam.aetherii.block.portal.AetherPortalShape;
import com.aetherteam.aetherii.blockentity.AlkahestPurifierBlockEntity;
import com.aetherteam.aetherii.blockentity.AltarBlockEntity;
import com.aetherteam.aetherii.blockentity.AmberHourglassBlockEntity;
import com.aetherteam.aetherii.inventory.menu.ArkeniumForgeMenu;
import com.aetherteam.aetherii.inventory.AetherIIRecipeBookTypes;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.item.components.ReinforcementTier;
import com.aetherteam.aetherii.world.AetherIIPoi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.stats.RecipeBookSettings;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class AetherMechanicsGameTests {
    @GameTest
    public void independentRecipeBooks(GameTestHelper helper) {
        var altar = AetherIIRecipeBookTypes.ALTAR;
        var hourglass = AetherIIRecipeBookTypes.AMBER_HOURGLASS;
        var purifier = AetherIIRecipeBookTypes.ALKAHEST_PURIFIER;
        var books = new RecipeBookSettings();
        helper.assertTrue(!books.isOpen(altar), "Altar starts open");
        books.setOpen(altar, true);
        books.setFiltering(hourglass, true);
        books.setOpen(purifier, true);
        books.setFiltering(purifier, true);
        books.setFiltering(RecipeBookType.FURNACE, true);
        var copy = books.copy();
        books.setOpen(altar, false);
        var saved = RecipeBookSettings.MAP_CODEC.codec();
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var loaded = saved.parse(ops, saved.encodeStart(ops, copy).getOrThrow()).getOrThrow();
        var buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            RecipeBookSettings.STREAM_CODEC.encode(buf, loaded);
            books.replaceFrom(RecipeBookSettings.STREAM_CODEC.decode(buf));
            helper.assertTrue(!buf.isReadable(), "Trailing book settings");
        } finally {
            buf.release();
        }
        helper.assertTrue(books.isOpen(altar) && !books.isFiltering(altar), "Altar settings");
        helper.assertTrue(!books.isOpen(hourglass) && books.isFiltering(hourglass), "Hourglass settings");
        helper.assertTrue(books.isOpen(purifier) && books.isFiltering(purifier), "Purifier settings");
        helper.assertTrue(!books.isOpen(RecipeBookType.FURNACE) && books.isFiltering(RecipeBookType.FURNACE), "Furnace settings");
        helper.succeed();
    }

    @GameTest
    public void waterOpensPortalX(GameTestHelper helper) {
        checkPortal(helper, Direction.EAST);
    }

    @GameTest
    public void waterOpensPortalZ(GameTestHelper helper) {
        checkPortal(helper, Direction.SOUTH);
    }

    private static void checkPortal(GameTestHelper helper, Direction across) {
        var level = helper.getLevel();
        var axis = across.getAxis();
        var origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var inside = origin.relative(across).above();
        var gap = inside.above(3);
        for (int x = 0; x <= 3; x++) {
            for (int y = 0; y <= 4; y++) {
                var pos = origin.relative(across, x).above(y);
                if (pos.equals(gap)) continue;
                if (x == 0 || x == 3 || y == 0 || y == 4) {
                    level.setBlock(pos, Blocks.GLOWSTONE.defaultBlockState(), 2);
                }
            }
        }
        helper.assertTrue(AetherPortalShape.findEmptyAetherPortalShape(level, inside, axis).isEmpty(), "Incomplete frame accepted");
        level.setBlockAndUpdate(gap, Blocks.GLOWSTONE.defaultBlockState());
        helper.assertTrue(AetherPortalShape.findEmptyAetherPortalShape(level, inside, axis).isPresent(), "Complete frame rejected");
        level.setBlockAndUpdate(inside, Blocks.WATER.defaultBlockState());
        helper.assertTrue(AetherPortalShape.findAnyShape(level, inside, axis).isComplete(), "Water failed to open portal");
        helper.assertTrue(PoiTypes.forState(level.getBlockState(inside)).orElseThrow().is(AetherIIPoi.AETHER_PORTAL),
                "Portal state absent from the POI index");
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 3; y++) {
                var portal = level.getBlockState(inside.relative(across, x).above(y));
                helper.assertTrue(portal.is(AetherIIBlocks.AETHER_PORTAL) && portal.getValue(AetherPortalBlock.AXIS) == axis,
                        "Wrong portal block or axis");
            }
        }
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(level.getPoiManager().exists(inside, poi -> poi.is(AetherIIPoi.AETHER_PORTAL)), "Portal not recorded");
            level.setBlockAndUpdate(origin.above(), Blocks.AIR.defaultBlockState());
            helper.assertTrue(!level.getBlockState(inside).is(AetherIIBlocks.AETHER_PORTAL), "Portal survived broken frame");
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(!level.getPoiManager().exists(inside, poi -> poi.is(AetherIIPoi.AETHER_PORTAL)), "Stale portal");
                helper.succeed();
            });
        });
    }

    // Large frames must not overlap neighbouring GameTest structures.
    private record Frame(int width, int height) implements BlockGetter {
        @Override public int getHeight() { return height + 2; }
        @Override public int getMinY() { return 0; }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            int x = pos.getX(), y = pos.getY();
            boolean frame = pos.getZ() == 0 && (x == 0 || x == width + 1 || y == 0 || y == height + 1);
            return (frame ? Blocks.GLOWSTONE : Blocks.AIR).defaultBlockState();
        }

        boolean valid() {
            return AetherPortalShape.findAnyShape(this, new BlockPos(1, 1, 0), Direction.Axis.X).isValid();
        }
    }

    @GameTest
    public void portalOpeningLimits(GameTestHelper helper) {
        helper.assertTrue(new Frame(2, 3).valid(), "Minimum frame rejected");
        helper.assertTrue(new Frame(21, 21).valid(), "Maximum frame rejected");
        helper.assertTrue(!new Frame(1, 3).valid(), "Too narrow");
        helper.assertTrue(!new Frame(2, 2).valid(), "Too low");
        helper.assertTrue(!new Frame(22, 21).valid(), "Too wide");
        helper.assertTrue(!new Frame(21, 22).valid(), "Too high");
        helper.succeed();
    }

    @GameTest
    public void altarConsumesOnlyOnSuccess(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, AetherIIBlocks.ALTAR.defaultBlockState());
        var altar = (AltarBlockEntity) level.getBlockEntity(pos);
        altar.setItem(0, new ItemStack(AetherIIItems.INERT_ARKENIUM));
        altar.setItem(1, new ItemStack(AetherIIItems.AMBROSIUM_SHARD));
        altar.setItem(2, new ItemStack(AetherIIItems.AMBROSIUM_SHARD));
        Runnable tick = () -> AltarBlockEntity.serverTick(level, pos, level.getBlockState(pos), altar);
        for (int i = 0; i < 200; i++) tick.run();
        helper.assertTrue(altar.getItem(9).isEmpty() && !altar.getItem(0).isEmpty(), "Altar ran without enough shards");
        altar.setItem(3, new ItemStack(AetherIIItems.AMBROSIUM_SHARD));
        altar.setItem(9, new ItemStack(Blocks.STONE));
        for (int i = 0; i < 200; i++) tick.run();
        helper.assertTrue(altar.getItem(9).is(Blocks.STONE.asItem()) && !altar.getItem(3).isEmpty(), "Blocked output was ignored");
        altar.setItem(9, ItemStack.EMPTY);
        for (int i = 0; i < 199; i++) tick.run();
        helper.assertTrue(altar.getItem(9).isEmpty(), "Early result");
        tick.run();
        for (int i = 0; i <= 3; i++) helper.assertTrue(altar.getItem(i).isEmpty(), "Input or fuel not consumed");
        for (int i = 0; i < 200; i++) tick.run();
        helper.assertTrue(altar.getItem(9).is(AetherIIItems.ARKENIUM_PLATE) && altar.getItem(9).getCount() == 1, "Expected one plate");
        helper.succeed();
    }

    @GameTest
    public void hourglassRestoresCorrobonite(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, AetherIIBlocks.AMBER_HOURGLASS.defaultBlockState());
        var hourglass = (AmberHourglassBlockEntity) level.getBlockEntity(pos);
        hourglass.setItem(0, new ItemStack(AetherIIItems.FOSSILIZED_CORROBONITE));
        hourglass.setItem(1, new ItemStack(AetherIIItems.GOLDEN_AMBER));
        for (int i = 0; i < 200; i++) AmberHourglassBlockEntity.serverTick(level, pos, level.getBlockState(pos), hourglass);
        helper.assertTrue(hourglass.getItem(0).isEmpty() && hourglass.getItem(1).isEmpty(), "Unused input or amber");
        int count = 0;
        for (int i = 2; i <= 4; i++) {
            var stack = hourglass.getItem(i);
            helper.assertTrue(stack.isEmpty() || stack.is(AetherIIItems.CORROBONITE_CRYSTAL), "Unexpected crystal");
            count += stack.getCount();
        }
        helper.assertTrue(count >= 1 && count <= 3, "Wrong number of crystals");
        helper.succeed();
    }

    @GameTest
    public void forgeValidatesEveryTierBeforeCharging(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var slots = new SimpleContainer(11);
        var menu = new ArkeniumForgeMenu(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), slots);
        slots.setItem(0, new ItemStack(AetherIIItems.BEAST_PELT_BOOTS));
        helper.assertTrue(!menu.upgradeItem(access, ReinforcementTier.FOURTH), "Accepted a nonexistent tier");
        slots.setItem(0, new ItemStack(AetherIIItems.ARKENIUM_BOOTS));
        slots.setItem(1, new ItemStack(AetherIIItems.ARKENIUM_PLATE, 4));
        slots.setItem(2, new ItemStack(AetherIIItems.CORROBONITE_CRYSTAL));
        helper.assertTrue(!menu.upgradeItem(access, ReinforcementTier.SECOND), "Skipped the cost of the first tier");
        slots.setItem(1, new ItemStack(AetherIIItems.ARKENIUM_PLATE, 5));
        slots.setItem(2, new ItemStack(AetherIIItems.GOLDEN_AMBER));
        helper.assertTrue(!menu.upgradeItem(access, ReinforcementTier.SECOND), "Accepted wrong material");
        helper.assertTrue(!menu.getInput().has(AetherIIDataComponents.REINFORCEMENT_TIER)
                && menu.getPrimaryMaterial().getCount() == 5 && menu.getSecondaryMaterial().getCount() == 1, "Rejected upgrade changed slots");
        slots.setItem(2, new ItemStack(AetherIIItems.CORROBONITE_CRYSTAL));
        helper.assertTrue(menu.upgradeItem(access, ReinforcementTier.SECOND), "Valid two-tier upgrade rejected");
        helper.assertTrue(menu.getInput().get(AetherIIDataComponents.REINFORCEMENT_TIER) == ReinforcementTier.SECOND
                && menu.getPrimaryMaterial().isEmpty() && menu.getSecondaryMaterial().isEmpty(), "Wrong tier or cost");
        helper.assertTrue(!menu.upgradeItem(access, ReinforcementTier.SECOND), "Repeated upgrade accepted");
        helper.succeed();
    }

    @GameTest
    public void purifierReturnsCanisterAndDust(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, AetherIIBlocks.ALKAHEST_PURIFIER.defaultBlockState());
        var purifier = (AlkahestPurifierBlockEntity) level.getBlockEntity(pos);
        purifier.setItem(0, new ItemStack(AetherIIItems.IRRADIATED_ARMOR));
        purifier.setItem(1, new ItemStack(AetherIIItems.ARKENIUM_ALKAHEST_CANISTER));
        for (int i = 0; i < 200; i++) AlkahestPurifierBlockEntity.serverTick(level, pos, level.getBlockState(pos), purifier);
        helper.assertTrue(purifier.getItem(0).isEmpty() && purifier.getItem(1).is(AetherIIItems.ARKENIUM_CANISTER), "Wrong remainder");
        helper.assertTrue(purifier.getItem(5).getCount() == 1, "Expected one recovered item");
        var dust = purifier.getItem(6);
        helper.assertTrue(dust.is(AetherIIItems.IRRADIATED_DUST) && dust.getCount() >= 1 && dust.getCount() <= 3, "Wrong dust byproduct");
        helper.succeed();
    }
}
