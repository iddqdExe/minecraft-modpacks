package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MultiPlayerGameMode.class)
abstract class MekanismClientUseMixin {
    @WrapMethod(method = "useItemOn")
    private InteractionResult mekanism$click(LocalPlayer player, InteractionHand hand,
          BlockHitResult hit, Operation<InteractionResult> use) {
        return ItemHooks.withClick(player, hand, hit.getBlockPos(), () -> use.call(player, hand, hit));
    }

    // Вторая логическая переменная — пропустить блок при приседании с занятой рукой.
    @ModifyVariable(method = "performUseItemOn", at = @At("STORE"), ordinal = 1)
    private boolean mekanism$skipBlock(boolean secondary) {
        return ItemHooks.skipBlock(secondary);
    }

    @ModifyExpressionValue(method = "performUseItemOn", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean mekanism$skipItem(boolean cooldown) {
        return ItemHooks.skipItem(cooldown);
    }
}
