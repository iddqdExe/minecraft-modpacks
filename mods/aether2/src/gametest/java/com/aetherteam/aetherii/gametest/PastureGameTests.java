package com.aetherteam.aetherii.gametest;

import net.minecraft.util.Mth;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.entity.ai.goal.EatAetherGrassGoal;
import com.aetherteam.aetherii.entity.monster.Swet;
import com.aetherteam.aetherii.entity.passive.AetherAnimal;
import com.aetherteam.aetherii.entity.passive.AetherTamableAnimal;
import com.aetherteam.aetherii.entity.passive.Sheepuff;
import com.aetherteam.aetherii.item.AetherIIItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;

import static com.aetherteam.aetherii.entity.AetherIIEntityTypes.*;

public class PastureGameTests {
    private static final BlockPos FEET = new BlockPos(3, 2, 3);

    @GameTest
    public void pastureAndLight(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(FEET);
        for (var ground : new net.minecraft.world.level.block.Block[]{AetherIIBlocks.AETHER_GRASS_BLOCK, Blocks.STONE}) {
            world.setBlockAndUpdate(pos.below(), ground.defaultBlockState());
            for (int light : new int[]{8, 9}) {
                LevelAccessor view = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(),
                        new Class<?>[]{LevelAccessor.class}, (proxy, method, args) ->
                                method.getName().equals("getRawBrightness") ? light : method.invoke(world, args));
                boolean ok = ground == AetherIIBlocks.AETHER_GRASS_BLOCK && light == 9;
                var reason = EntitySpawnReason.NATURAL;
                h.assertTrue(AetherAnimal.checkAetherAnimalSpawnRules(PHYG, view, reason, pos, world.getRandom()) == ok,
                        "Phyg " + ground + light);
                h.assertTrue(AetherTamableAnimal.checkAetherAnimalSpawnRules(AERBUNNY, view, reason, pos, world.getRandom()) == ok,
                        "Aerbunny " + ground + light);
            }
            float weight = ground == Blocks.STONE ? world.getMaxLocalRawBrightness(pos) - 0.5f : 10;
            h.assertTrue(PHYG.create(world, EntitySpawnReason.COMMAND).getWalkTargetValue(pos, world) == weight, "Вес Phyg");
            h.assertTrue(AERBUNNY.create(world, EntitySpawnReason.COMMAND).getWalkTargetValue(pos, world) == weight, "Вес Aerbunny");
        }
        h.succeed();
    }

    @GameTest
    public void collarAndMilking(GameTestHelper h) {
        var world = h.getLevel();
        var pig = PHYG.create(world, EntitySpawnReason.COMMAND);
        var collar = pig.getLeashOffset();
        h.assertTrue(collar.x == 0 && Math.abs(collar.y / pig.getEyeHeight() - 0.6) < 1e-6
                && Math.abs(collar.z / pig.getBbWidth() - 0.4) < 1e-6, "Поводок");
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        var cow = FLYING_COW.create(world, EntitySpawnReason.COMMAND);
        cow.setBaby(true);
        player.setItemInHand(hand, Items.BUCKET.getDefaultInstance());
        cow.mobInteract(player, hand);
        h.assertTrue(player.getItemInHand(hand).is(Items.BUCKET), "Телёнок дал молоко");
        cow.setBaby(false);
        cow.mobInteract(player, hand);
        h.assertTrue(player.getItemInHand(hand).is(Items.MILK_BUCKET), "Нет молока");
        player.setItemInHand(hand, Items.BUCKET.getDefaultInstance());
        player.setItemInHand(InteractionHand.OFF_HAND, AetherIIItems.VALKYRIE_WINGS.getDefaultInstance());
        cow.mobInteract(player, hand);
        h.assertTrue(player.getItemInHand(hand).is(Items.BUCKET) && player.getVehicle() == cow, "Приоритет посадки");
        player.stopRiding();
        h.succeed();
    }

    @GameTest
    public void grazingAndShearing(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(FEET);
        var sheep = SHEEPUFF.create(world, EntitySpawnReason.COMMAND);
        sheep.setPos(Vec3.atBottomCenterOf(pos));
        var goal = new EatAetherGrassGoal(sheep);
        for (int n = 0; n < 2; n++) {
            world.setBlockAndUpdate(pos.below(), AetherIIBlocks.AETHER_GRASS_BLOCK.defaultBlockState());
            if (n == 0) world.setBlockAndUpdate(pos, Blocks.SHORT_GRASS.defaultBlockState());
            goal.start();
            h.assertTrue(goal.getEatAnimationTick() > 0, "Нет таймера");
            for (int i = 0; i < 40; i++) goal.tick();
            h.assertTrue(!goal.canContinueToUse() && world.isEmptyBlock(pos), "Поедание травы");
            h.assertTrue(sheep.getPuffed() == (n == 1), "Число кормлений");
        }
        h.assertTrue(world.getBlockState(pos.below()).is(AetherIIBlocks.AETHER_DIRT), "Нет земли");
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, Items.DYE.cyan().getDefaultInstance());
        sheep.mobInteract(player, hand);
        h.assertTrue(sheep.getColor() == Sheepuff.SheepuffColor.CYAN && player.getItemInHand(hand).isEmpty(), "Окраска");
        sheep = reload(h, sheep);
        var shears = Items.SHEARS.getDefaultInstance();
        player.setItemInHand(hand, shears);
        sheep.mobInteract(player, hand);
        h.assertTrue(!sheep.getPuffed() && sheep.readyForShearing() && shears.getDamageValue() == 1, "Первый слой");
        collectWool(h, pos, 2, 4);
        sheep.mobInteract(player, hand);
        h.assertTrue(sheep.isSheared() && !sheep.readyForShearing() && shears.getDamageValue() == 2, "Второй слой");
        collectWool(h, pos, 1, 3);
        var other = reload(h, sheep);
        other.ate();
        h.assertTrue(other.readyForShearing(), "Отрастание");
        other.handleEntityEvent(EatAetherGrassGoal.EAT_START_EVENT);
        h.assertTrue(other.getHeadEatPositionScale(0.5f) == 0.125f && other.getHeadEatAngleScale(0) > 0.6f, "Анимация");
        h.assertTrue(((Sheepuff) other.getBreedOffspring(world, sheep)).getColor() == other.getColor(), "Цвет потомства");
        h.succeed();
    }

    private static Sheepuff reload(GameTestHelper h, Sheepuff sheep) {
        var world = h.getLevel();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
        sheep.saveWithoutId(saved);
        var tag = saved.buildResult();
        var copy = SHEEPUFF.create(world, EntitySpawnReason.COMMAND);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
        h.assertTrue(tag.getBoolean("Puffed").orElseThrow() == sheep.getPuffed()
                && tag.getBoolean("Sheared").orElseThrow() == sheep.isSheared()
                && tag.getInt("Color").orElseThrow() == sheep.getColor().id()
                && copy.getPuffed() == sheep.getPuffed() && copy.isSheared() == sheep.isSheared()
                && copy.getColor() == sheep.getColor(), "Потеря состояния Sheepuff");
        return copy;
    }

    private static void collectWool(GameTestHelper h, BlockPos pos, int min, int max) {
        var wool = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
        h.assertTrue(wool.size() >= min && wool.size() <= max, "Число предметов шерсти " + wool.size());
        for (var drop : wool) {
            h.assertTrue(drop.getItem().is(AetherIIBlocks.CYAN_CLOUDWOOL.asItem()) && drop.getItem().getCount() == 1,
                    "Неверная шерсть " + drop.getItem());
            drop.discard();
        }
    }

    @GameTest
    public void swetDiagonalLedge(GameTestHelper h) {
        var world = h.getLevel();
        var swet = BLUE_SWET.create(world, EntitySpawnReason.COMMAND);
        var edge = h.absolutePos(FEET).above(20);
        swet.setPos(edge.getX(), edge.getY(), edge.getZ() + 0.5);
        swet.setOnGround(true);
        var course = new Swet.SwetRandomDirectionGoal(swet);
        var jump = new Swet.SwetKeepOnJumpingGoal(swet);
        var driver = (Swet.SwetMoveControl) swet.getMoveControl();
        var landing = edge.offset(-2, -1, 2);
        for (boolean supported : new boolean[]{true, false}) {
            world.setBlockAndUpdate(landing, (supported ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            world.setBlockAndUpdate(landing.east(), (supported ? Blocks.AIR : Blocks.STONE).defaultBlockState());
            driver.setDirection(30, false);
            course.tick();
            h.assertTrue(jump.canUse() == supported, "Курс 30° должен проверять опору в (1, 5), опора=" + supported);
        }
        h.succeed();
    }

    @GameTest
    public void swetHops(GameTestHelper h) {
        var world = h.getLevel();
        var swet = BLUE_SWET.create(world, EntitySpawnReason.COMMAND);
        var pos = h.absolutePos(FEET);
        swet.setPos(Vec3.atBottomCenterOf(pos.above(20)));
        swet.setOnGround(true);
        swet.setYRot(0);
        var course = new Swet.SwetRandomDirectionGoal(swet);
        var jump = new Swet.SwetKeepOnJumpingGoal(swet);
        var driver = (Swet.SwetMoveControl) swet.getMoveControl();
        driver.setDirection(0, false);
        h.assertTrue(course.canUse(), "Не выбирает курс");
        course.tick();
        h.assertTrue(!jump.canUse(), "Прыжок в пропасть");
        driver.tick();
        h.assertTrue(Math.abs(Mth.wrapDegrees(swet.getYRot())) == 90, "Разворот " + swet.getYRot());
        swet.setPos(Vec3.atBottomCenterOf(pos));
        world.setBlockAndUpdate(pos.north(2).below(), Blocks.STONE.defaultBlockState());
        course.tick();
        h.assertTrue(jump.canUse(), "Запрет прыжка");
        jump.tick();
        driver.tick();
        h.assertTrue(swet.getSpeed() > 0, "Нет прыжка");
        jump.tick();
        driver.tick();
        h.assertTrue(swet.getSpeed() == 0, "Нет задержки");
        h.succeed();
    }
}
