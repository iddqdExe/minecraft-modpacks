package mekanism.port.mixin;

import mekanism.port.neo.registries.DeferredHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TypedInstance.class)
interface TypedInstanceMixin {
    // Конструктор ItemStack(Holder, int, patch) сохраняет обёртку, декодирование возвращает запись реестра.
    @Inject(method = "is(Lnet/minecraft/core/Holder;)Z", at = @At("HEAD"), cancellable = true)
    private void mekanism$registeredHolder(Holder<?> candidate, CallbackInfoReturnable<Boolean> result) {
        Holder<?> stored = ((TypedInstance<?>) this).typeHolder();
        if ((stored instanceof DeferredHolder<?, ?> || candidate instanceof DeferredHolder<?, ?>)
                && stored != null && candidate != null && stored.isBound() && candidate.isBound()) {
            result.setReturnValue(stored.value() == candidate.value());
        }
    }
}
