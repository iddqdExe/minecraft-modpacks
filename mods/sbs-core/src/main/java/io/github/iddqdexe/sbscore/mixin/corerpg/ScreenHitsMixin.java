package io.github.iddqdexe.sbscore.mixin.corerpg;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** В 26.3 Screen сначала рисует фон с областями клика и только потом обычные виджеты. */
@Pseudo
@Mixin(targets = {
		"dev.nightbeam.corerpg.quests.client.screen.TeamScreen",
		"dev.nightbeam.corerpg.quests.client.screen.FilterEditorScreen"
}, remap = false)
abstract class ScreenHitsMixin {
	@Shadow(remap = false) @Final private List<?> hits;

	@Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
			at = @At("HEAD"), remap = false)
	private void sbsCore$clearPreviousHits(CallbackInfo ci) {
		hits.clear();
	}

	@Redirect(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
			at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"), allow = 1, remap = false)
	private void sbsCore$keepCurrentHits(List<?> list) {
		// mouseClicked читает области этого кадра до следующего extractBackground.
	}
}
