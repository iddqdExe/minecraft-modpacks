package io.github.iddqdexe.sbscore.mixin.client;

import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
	@Unique
	private static boolean sbsCore$checkedGc;

	@Unique
	private SystemToast sbsCore$gcHint;
	@Unique
	private long sbsCore$gcUntil;

	// В главном меню уведомления из общей очереди могут остаться невидимыми до входа в мир.
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void sbsCore$showGcHint(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
			float partialTick, CallbackInfo ci) {
		var client = Minecraft.getInstance();
		if (client.gui.overlay() != null) return;
		if (!sbsCore$checkedGc) {
			sbsCore$checkedGc = true;
			if (ManagementFactory.getGarbageCollectorMXBeans().stream().anyMatch(gc -> gc.getName().contains("ZGC"))) return;
			sbsCore$gcHint = new SystemToast(new SystemToast.SystemToastId(),
					Component.translatable("hint.sbs_core.zgc.title"), Component.translatable("hint.sbs_core.zgc.message"));
			sbsCore$gcUntil = Util.getMillis() + 15_000;
		}
		if (sbsCore$gcHint == null || Util.getMillis() >= sbsCore$gcUntil) return;
		graphics.nextStratum();
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(graphics.guiWidth() - sbsCore$gcHint.width() - 6, 26);
		sbsCore$gcHint.extractRenderState(graphics, client.font, 0);
		pose.popMatrix();
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void sbsCore$hideGcHint(CallbackInfo ci) {
		sbsCore$gcHint = null;
	}
}
