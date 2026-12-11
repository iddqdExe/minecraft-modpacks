package io.github.iddqdexe.sbscore.mixin.client;

import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Шкала голода на экране — только доступные деления. Иконки рисуются справа налево,
 * поэтому лишние просто исчезают слева.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Unique
	private int sbsCore$foodIcons = LevelHunger.VANILLA_MAX / 2;

	@Inject(method = "extractFood", at = @At("HEAD"))
	private void sbsCore$countFoodIcons(GuiGraphicsExtractor graphics, Player player, int top, int right, CallbackInfo ci) {
		this.sbsCore$foodIcons = (LevelHunger.maxFood(player) + 1) / 2;
	}

	/** Цикл по иконкам: for (i = 0; i < 10; i++). */
	@ModifyConstant(method = "extractFood", constant = @Constant(intValue = 10))
	private int sbsCore$foodIconLimit(int original) {
		return this.sbsCore$foodIcons;
	}
}
