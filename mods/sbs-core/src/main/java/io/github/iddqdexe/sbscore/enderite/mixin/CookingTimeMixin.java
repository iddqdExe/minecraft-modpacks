package io.github.iddqdexe.sbscore.enderite.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class CookingTimeMixin {
	// При закладке руда ещё закрыта, поэтому ваниль записала бы 200 тиков. Уже горящая домна
	// не пересчитает время при открытии. Даём ей прочитать оригинал только для расчёта таймера.
	@ModifyExpressionValue(method = "getTotalCookTime(Lnet/minecraft/server/level/ServerLevel;"
			+ "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)I",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;"
					+ "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/server/level/ServerLevel;)Ljava/util/Optional;"))
	private static Optional<RecipeHolder<?>> sbs$duration(Optional<RecipeHolder<?>> found, ServerLevel level,
			AbstractFurnaceBlockEntity furnace) {
		if (found.isPresent() || !(furnace instanceof BlastFurnaceBlockEntity)) return found;
		var stack = furnace.getItem(0);
		if (!EnderiteGate.locked(stack, level)) return found;
		return level.recipeAccess().byKey(EnderiteGate.SCRAP)
				.filter(holder -> holder.value() instanceof BlastingRecipe recipe && recipe.input().test(stack));
	}
}
