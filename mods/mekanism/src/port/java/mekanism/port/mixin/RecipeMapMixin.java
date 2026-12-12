package mekanism.port.mixin;

import mekanism.port.core.RecipeSerializersPayload;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RecipeMap.class)
abstract class RecipeMapMixin {
    // Fabric строит индекс по сериализаторам на выходе из RecipeMap.create, после конструктора.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void mekanism$selectRecipes(CallbackInfo ci) {
        RecipeSerializersPayload.from(((RecipeMap) (Object) this).values()).enableKnownSerializers();
    }
}
