package io.github.iddqdexe.sbscore.mixin.client;

import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
	@Unique
	private static boolean sbsCore$checkedGc;

	@Inject(method = "tick", at = @At("TAIL"))
	private void sbsCore$checkGc(CallbackInfo ci) {
		if (sbsCore$checkedGc) return;
		var gui = Minecraft.getInstance().gui;
		if (gui.overlay() != null) return;
		sbsCore$checkedGc = true;
		if (ManagementFactory.getGarbageCollectorMXBeans().stream().anyMatch(gc -> gc.getName().contains("ZGC"))) return;
		SystemToast.add(gui.toastManager(), new SystemToast.SystemToastId(15000),
				Component.translatable("hint.sbs_core.zgc.title"), Component.translatable("hint.sbs_core.zgc.message"));
	}
}
