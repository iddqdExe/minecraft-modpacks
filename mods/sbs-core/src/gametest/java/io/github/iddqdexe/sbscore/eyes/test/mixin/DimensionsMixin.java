package io.github.iddqdexe.sbscore.eyes.test.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// У штатного GameTest 26.3 пустой набор дополнительных измерений. Для тестов
// нужны реальные данные Holy Isles из серверных ресурсов порта.
@Mixin(GameTestServer.class)
abstract class DimensionsMixin {
	@ModifyExpressionValue(method = "lambda$create$1", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/core/MappedRegistry;freeze()Lnet/minecraft/core/Registry;"))
	private static Registry<LevelStem> sbs$dimensions(Registry<LevelStem> empty,
			@Local(argsOnly = true) WorldLoader.DataLoadContext data) {
		return data.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM);
	}
}
