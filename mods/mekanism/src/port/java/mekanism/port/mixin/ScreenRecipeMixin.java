package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.function.Function;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.IInputRecipeCache;
import mekanism.common.registration.impl.RecipeBookCategoryDeferredRegister.MekanismRecipeBookTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Предпросмотр и проверка ёмкости шкал вызывают поиск по входам. У клиента
// собственный реестр химикатов, поэтому в общей JVM ему нужны отдельные
// список рецептов и индекс. Оба строит и сбрасывает сам Mekanism.
@Mixin(MekanismRecipeType.class)
abstract class ScreenRecipeMixin {
    @Unique private static final String RECIPES = "getRecipes(Lnet/fabricmc/fabric/api/recipe/v1/sync/SynchronizedRecipes;)Ljava/util/List;";
    @Unique private IInputRecipeCache mekanism$screenInputs;
    @Unique private List<?> mekanism$screenRecipes;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void mekanism$createScreenCache(Identifier name, MekanismRecipeBookTypes categories,
                                            Function<Object, IInputRecipeCache> createInputs, CallbackInfo ci) {
        mekanism$screenInputs = createInputs.apply(this);
        mekanism$screenRecipes = List.of();
    }

    @Unique
    private static boolean mekanism$clientThread() {
        var client = Minecraft.getInstance();
        return client != null && client.isSameThread();
    }

    @ModifyExpressionValue(method = {"getInputCache", "clearCaches"}, require = 2, at = @At(value = "FIELD",
            target = "Lmekanism/common/recipe/MekanismRecipeType;inputCache:Lmekanism/common/recipe/lookup/cache/IInputRecipeCache;"))
    private IInputRecipeCache mekanism$inputs(IInputRecipeCache original) {
        return mekanism$clientThread() ? mekanism$screenInputs : original;
    }

    @ModifyExpressionValue(method = RECIPES, require = 2, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lmekanism/common/recipe/MekanismRecipeType;cachedRecipes:Ljava/util/List;"))
    private List<?> mekanism$recipes(List<?> original) {
        return mekanism$clientThread() ? mekanism$screenRecipes : original;
    }

    @WrapOperation(method = {RECIPES, "clearCaches"}, require = 2, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lmekanism/common/recipe/MekanismRecipeType;cachedRecipes:Ljava/util/List;"))
    private void mekanism$storeRecipes(MekanismRecipeType<?, ?, ?, ?, ?> type, List<?> recipes, Operation<Void> original) {
        if (mekanism$clientThread()) mekanism$screenRecipes = recipes;
        else original.call(type, recipes);
    }
}
