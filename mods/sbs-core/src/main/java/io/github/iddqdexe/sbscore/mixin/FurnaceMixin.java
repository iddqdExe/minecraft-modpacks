package io.github.iddqdexe.sbscore.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceMixin {
	// Список рецептов нужен для книги и достижений. Сам createExperience вызывают и машины Mekanism.
	@WrapWithCondition(method = "lambda$getRecipesToAwardAndPopExperience$0", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;createExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;IF)V"))
	private static boolean sbsCore$skipFurnaceExperience(ServerLevel level, Vec3 pos, int count, float experience) {
		return false;
	}
}
