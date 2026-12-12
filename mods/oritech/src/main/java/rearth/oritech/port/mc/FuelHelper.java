package rearth.oritech.port.mc;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Время горения топлива для машин, как у печи 26.3 (компонент COOKING_FUEL вместо карты данных furnace_fuels NeoForge). */
public final class FuelHelper {
    private FuelHelper() {
    }

    public static int burnDuration(ServerLevel level, BlockEntity blockEntity, ItemStack fuel) {
        // Тот же набор параметров, что BaseContainerBlockEntity.getLootContext; контейнер — одна стопка топлива
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, blockEntity.getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, blockEntity)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(blockEntity.getBlockPos()))
                .withParameter(LootContextParams.CONTAINER, new SimpleContainer(fuel.copy()))
                .create(LootContextParamSets.CONTAINER_PROCESS);
        var context = new LootContext.Builder(params).create(Optional.empty());
        return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }
}
