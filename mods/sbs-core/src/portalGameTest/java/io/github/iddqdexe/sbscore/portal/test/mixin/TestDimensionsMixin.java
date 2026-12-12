package io.github.iddqdexe.sbscore.portal.test.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// В 26.3 GameTestServer подставляет пустой реестр измерений. Для проверки перехода нужны настоящие Holy Isles.
@Mixin(GameTestServer.class)
abstract class TestDimensionsMixin {
	@ModifyArg(method = "lambda$create$1", index = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"))
	private static Registry<LevelStem> sbs$loadDimensions(Registry<LevelStem> empty,
			@Local(argsOnly = true) WorldLoader.DataLoadContext data) {
		return data.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM);
	}
}
