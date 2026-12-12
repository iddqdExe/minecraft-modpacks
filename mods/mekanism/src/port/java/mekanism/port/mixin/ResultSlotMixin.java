package mekanism.port.mixin;

import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.entity.player.PlayerEvent.ItemCraftedEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
abstract class ResultSlotMixin {
    @Shadow @Final private Player player;
    @Shadow @Final private CraftingContainer craftSlots;

    // И обычный клик, и быстрый перенос попадают сюда один раз при removeCount > 0.
    // Ингредиенты в сетке ещё не списаны.
    @Inject(method = "checkTakeAchievements", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/item/ItemStack;onCraftedBy(Lnet/minecraft/world/entity/player/Player;I)V"))
    private void mekanism$crafted(ItemStack stack, CallbackInfo ci) {
        if (!player.level().isClientSide()) {
            NeoForge.EVENT_BUS.post(new ItemCraftedEvent(player, stack, craftSlots));
        }
    }
}
