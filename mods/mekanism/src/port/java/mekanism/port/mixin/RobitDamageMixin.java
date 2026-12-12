package mekanism.port.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import mekanism.common.entity.EntityRobit;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityRobit.class)
abstract class RobitDamageMixin {
    // У Robit всего 1 HP. Minecraft записывает урон после поглощения до ограничения здоровья нулём.
    // Сохраняем исходную транзакцию Robit и передаём ей полную величину последнего удара.
    @ModifyArg(method = "actuallyHurt", at = @At(value = "INVOKE",
          target = "Lmekanism/common/entity/EntityRobit;onDamageTaken(F)V"), index = 0)
    private float mekanism$damageTaken(float lostHealth, @Local(argsOnly = true) DamageSource source) {
        var entries = ((EntityRobit) (Object) this).getCombatTracker().entries;
        if (entries.isEmpty() || entries.getLast().source() != source) {
            return lostHealth;
        }
        return entries.getLast().damage();
    }
}
