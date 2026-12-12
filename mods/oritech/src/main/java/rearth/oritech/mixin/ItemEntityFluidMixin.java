package rearth.oritech.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rearth.oritech.port.neo.fluids.EntityFluidPhysics;

/** Порт: в жидкостях Oritech предмет двигает FluidType.setItemMovement вместо гравитации, как ItemEntity.tick NeoForge. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityFluidMixin {
    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;applyGravity()V"))
    private boolean oritech$moveInOritechFluid(ItemEntity self) {
        var type = EntityFluidPhysics.typeAt(self, 0.1);
        if (type == null) return true;
        type.setItemMovement(self);
        return false;
    }
}
