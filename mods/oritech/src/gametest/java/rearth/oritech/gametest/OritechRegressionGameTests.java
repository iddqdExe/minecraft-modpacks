package rearth.oritech.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import rearth.oritech.api.transfer.item.SimpleInventoryStorage;
import rearth.oritech.block.entity.arcane.StabilizedEnchanterBlockEntity;
import rearth.oritech.init.FluidContent;
import rearth.oritech.port.neo.capabilities.BlockCapabilityCache;
import rearth.oritech.port.neo.capabilities.Capabilities;
import rearth.oritech.util.LaserMachinePlayer;

import java.util.UUID;

/**
 * Регрессии, найденные финальным ревью порта: каждая проверка падала до исправления.
 * Жидкости — столб из источников в стеклянной шахте на полу из стекла, x = z = 2, y = 1..6.
 */
public class OritechRegressionGameTests {

    // C1: в добыче зомби бывает стопка из 0 предметов (set_count 0..2); захват лазера не должен ронять сервер.
    @GameTest(maxTicks = 20)
    public void laserCollectsDropsWithoutCrashing(GameTestHelper helper) {
        var level = helper.getLevel();
        var inventory = new SimpleInventoryStorage(9, () -> {});
        var laser = new LaserMachinePlayer(level, new GameProfile(UUID.randomUUID(), "oritech_laser"), inventory);
        for (int i = 0; i < 30; i++) {
            var zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
            zombie.hurtServer(level, level.damageSources().source(DamageTypes.LIGHTNING_BOLT, laser), 1000f);
        }
        var flesh = inventory.getStacks().stream().filter(stack -> stack.is(Items.ROTTEN_FLESH)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(flesh > 0, "laser collected rotten flesh: " + flesh);
        helper.succeed();
    }

    // I1: кэш хранилища в выгруженном чанке не грузит этот чанк.
    @GameTest
    public void capabilityCacheDoesNotLoadChunks(GameTestHelper helper) {
        var level = helper.getLevel();
        var far = helper.absolutePos(BlockPos.ZERO).offset(16 * 2000, 0, 16 * 2000);
        helper.assertFalse(level.isLoaded(far), "target chunk is unloaded before the lookup");
        var cache = BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, far, Direction.UP);
        helper.assertTrue(cache.getCapability() == null, "no capability in an unloaded chunk");
        helper.assertFalse(level.isLoaded(far), "lookup did not load the chunk");
        helper.succeed();
    }

    // I2: пар поднимает сущности.
    @GameTest(maxTicks = 100)
    public void steamLiftsLivingEntities(GameTestHelper helper) {
        fluidShaft(helper, FluidContent.STILL_STEAM_BLOCK.get().defaultBlockState());
        var stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(2.5, 1.0, 2.5));
        var startY = stand.getY();
        helper.succeedWhen(() -> helper.assertTrue(stand.getY() > startY + 1.5, "armor stand rose in steam: " + (stand.getY() - startY)));
    }

    // I2: пар поднимает выброшенные предметы.
    @GameTest(maxTicks = 100)
    public void steamLiftsItems(GameTestHelper helper) {
        fluidShaft(helper, FluidContent.STILL_STEAM_BLOCK.get().defaultBlockState());
        var item = helper.spawnItem(Items.IRON_INGOT, new Vec3(2.5, 1.2, 2.5));
        var startY = item.getY();
        helper.succeedWhen(() -> helper.assertTrue(item.getY() > startY + 1.5, "item rose in steam: " + (item.getY() - startY)));
    }

    // I2: нефть водоподобна — в ней тонут медленно, а не падают, как в воздухе.
    @GameTest(maxTicks = 40)
    public void entitiesSinkSlowlyInOil(GameTestHelper helper) {
        fluidShaft(helper, FluidContent.STILL_OIL_BLOCK.get().defaultBlockState());
        var stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(2.5, 5.0, 2.5));
        var startY = stand.getY();
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(stand.getY() > startY - 1.0, "armor stand sank slowly in oil: " + (startY - stand.getY()));
            helper.succeed();
        });
    }

    // I2: предмет в нефти не проваливается сквозь неё под обычной гравитацией.
    @GameTest(maxTicks = 40)
    public void itemsDoNotFallThroughOil(GameTestHelper helper) {
        fluidShaft(helper, FluidContent.STILL_OIL_BLOCK.get().defaultBlockState());
        var item = helper.spawnItem(Items.IRON_INGOT, new Vec3(2.5, 5.2, 2.5));
        var startY = item.getY();
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(item.getY() > startY - 1.0, "item drifted slowly in oil: " + (startY - item.getY()));
            helper.succeed();
        });
    }

    // I2: жидкость Oritech гасит накопленную высоту падения (fallDistanceModifier), как вода в ванили.
    @GameTest(maxTicks = 20)
    public void oilSoftensFalls(GameTestHelper helper) {
        fluidShaft(helper, FluidContent.STILL_OIL_BLOCK.get().defaultBlockState());
        var stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(2.5, 3.0, 2.5));
        stand.fallDistance = 10;
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(stand.fallDistance < 6, "fall distance in oil: " + stand.fallDistance);
            helper.succeed();
        });
    }

    // Зачарованную книгу можно дообогащать в стабилизированном зачарователе, как в оригинале на NeoForge.
    @GameTest
    public void stabilizedEnchanterAcceptsEnchantedBooks(GameTestHelper helper) {
        var sharpness = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        helper.assertTrue(StabilizedEnchanterBlockEntity.supportsEnchantment(new ItemStack(Items.ENCHANTED_BOOK), sharpness), "enchanted book accepts sharpness");
        helper.assertTrue(StabilizedEnchanterBlockEntity.supportsEnchantment(new ItemStack(Items.DIAMOND_SWORD), sharpness), "sword accepts sharpness");
        helper.assertFalse(StabilizedEnchanterBlockEntity.supportsEnchantment(new ItemStack(Items.STONE), sharpness), "stone rejects sharpness");
        helper.succeed();
    }

    /** Шахта 1×1 из источников жидкости на y = 1..6 в стекле, с полом и крышкой. */
    private static void fluidShaft(GameTestHelper helper, BlockState fluid) {
        var glass = Blocks.GLASS.defaultBlockState();
        for (int y = 0; y <= 7; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var inside = dx == 0 && dz == 0 && y >= 1 && y <= 6;
                    helper.setBlock(new BlockPos(2 + dx, y, 2 + dz), inside ? fluid : glass);
                }
            }
        }
    }
}
