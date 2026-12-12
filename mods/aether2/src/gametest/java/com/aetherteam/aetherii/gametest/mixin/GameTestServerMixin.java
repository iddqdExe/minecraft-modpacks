package com.aetherteam.aetherii.gametest.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameTestServer.class)
abstract class GameTestServerMixin {
    // В 26.3 у тестового пресета bake получает пустой реестр. Оставляем плоский мир
    // тестов и подключаем измерения пакетов так же, как при создании обычного мира.
    @ModifyArg(method = "lambda$create$1", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"))
    private static Registry<LevelStem> aetherII$datapackDimensions(Registry<LevelStem> empty,
            @Local(argsOnly = true) WorldLoader.DataLoadContext context) {
        return context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM);
    }
}
