package mekanism.port.mixin;

import mekanism.port.neo.registries.DeferredHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TypedInstance.class)
interface TypedInstanceMixin {
    // Vanilla сравнивает ссылки по идентичности. После декодирования в стеке лежит запись реестра.
    @ModifyVariable(method = "is(Lnet/minecraft/core/Holder;)Z", at = @At("HEAD"), argsOnly = true)
    private Holder<?> mekanism$registeredHolder(Holder<?> candidate) {
        return candidate instanceof DeferredHolder<?, ?> ref && ref.isBound() ? ref.getDelegate() : candidate;
    }
}
