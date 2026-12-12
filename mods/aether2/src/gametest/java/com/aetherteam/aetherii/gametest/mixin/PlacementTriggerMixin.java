package com.aetherteam.aetherii.gametest.mixin;

import com.aetherteam.aetherii.gametest.InteractionGameTests;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemUsedOnLocationTrigger.class)
abstract class PlacementTriggerMixin {
    @Inject(method = "trigger", at = @At("HEAD"))
    private void recordPlacement(ServerPlayer player, BlockPos pos, ItemInstance item, CallbackInfo callback) {
        if ((Object) this == CriteriaTriggers.PLACED_BLOCK) InteractionGameTests.placedAt = pos;
    }
}
