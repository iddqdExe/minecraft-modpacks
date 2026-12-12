package mekanism.port.tests.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Только для теста руд. GameTestServer использует зерно 0, меняем лишь плоский пресет. */
@Mixin(GameTestServer.class)
abstract class NormalPresetMixin {
    @Redirect(method = "lambda$create$1", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/levelgen/presets/WorldPresets;FLAT_ALL_DIMENSIONS:Lnet/minecraft/resources/ResourceKey;"))
    private static ResourceKey<WorldPreset> normalOverworld() {
        return WorldPresets.NORMAL;
    }
}
