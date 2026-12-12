package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import mekanism.api.chemical.Chemical;
import mekanism.api.datamaps.chemical.attribute.HeatedCoolant;
import mekanism.client.recipe_viewer.recipe.BoilerRecipeViewerRecipe;
import mekanism.port.core.client.BoilerRecipeInputs;
import mekanism.port.neo.registries.datamaps.DataMapType;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BoilerRecipeViewerRecipe.class)
abstract class BoilerRecipeViewerMixin {
    // Используем расчёт Mekanism с теплоносителями данного соединения, не затрагивая физику бойлера.
    @WrapOperation(method = "getBoilerRecipes", at = @At(value = "INVOKE",
            target = "Lmekanism/port/neo/registries/datamaps/DataMapType;getDataMap(Lnet/minecraft/core/HolderLookup$RegistryLookup;)Ljava/util/Map;"))
    private static Map<ResourceKey<Chemical>, HeatedCoolant> mekanism$coolants(DataMapType<Chemical, HeatedCoolant> type,
            HolderLookup.RegistryLookup<Chemical> registry, Operation<Map<ResourceKey<Chemical>, HeatedCoolant>> original) {
        var synced = BoilerRecipeInputs.forRegistry(registry);
        return synced == null ? original.call(type, registry) : synced.values();
    }
}
