package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerPlayerGameMode.class)
abstract class MekanismServerUseMixin {
    @WrapMethod(method = "useItemOn")
    private InteractionResult mekanism$click(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
          BlockHitResult hit, Operation<InteractionResult> use) {
        return ItemHooks.withClick(player, hand, hit.getBlockPos(), () -> use.call(player, level, stack, hand, hit));
    }

    // Вторая логическая переменная — пропустить блок при приседании с занятой рукой.
    @ModifyVariable(method = "useItemOn", at = @At("STORE"), ordinal = 1)
    private boolean mekanism$skipBlock(boolean secondary) {
        return ItemHooks.skipBlock(secondary);
    }

    @ModifyExpressionValue(method = "useItemOn", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean mekanism$skipItem(boolean cooldown) {
        return ItemHooks.skipItem(cooldown);
    }
}
