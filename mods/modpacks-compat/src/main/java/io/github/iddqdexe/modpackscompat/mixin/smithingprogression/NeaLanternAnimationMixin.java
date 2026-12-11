package io.github.iddqdexe.modpackscompat.mixin.smithingprogression;

import io.github.iddqdexe.modpackscompat.compat.SmithingProgressionLanterns;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Замена NeaLanternMixin из Smithing Progression для NEA 1.12: фонари руды из Smithing Progression
 * добавляются в список фонарей NEA и получают его анимацию в руке.
 */
@Pseudo
@Mixin(targets = "dev.tr7zw.notenoughanimations.animations.held.LanternAnimation", remap = false)
public abstract class NeaLanternAnimationMixin {
	@Shadow(remap = false)
	private Set<Object> lanternItems;

	@Inject(method = "onLoad", at = @At("TAIL"), remap = false)
	private void modpacksCompat$addSmithingProgressionLanterns(CallbackInfo ci) {
		SmithingProgressionLanterns.addTo(this.lanternItems);
	}
}
