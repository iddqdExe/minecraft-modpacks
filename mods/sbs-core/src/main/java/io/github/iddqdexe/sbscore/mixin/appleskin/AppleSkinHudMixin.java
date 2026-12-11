package io.github.iddqdexe.sbscore.mixin.appleskin;

import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Подсказки AppleSkin рассчитаны на 10 делений голода. На малой шкале они вылезали на место скрытых делений:
 * превью «сколько восстановит еда» и подложка истощения. Поправляем числа на входе в публичные методы отрисовки
 * AppleSkin 3.0.10 — сами методы не меняем.
 *
 * <p>Конфиг этого миксина необязательный: без AppleSkin или после изменения его методов игра не падает.
 */
@Pseudo
@Mixin(targets = "squeek.appleskin.client.HUDOverlayHandler", remap = false)
public abstract class AppleSkinHudMixin {
	/** Превью еды: не больше, чем осталось места в шкале. */
	@ModifyVariable(
			method = "drawHungerOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/client/Minecraft;IIFZI)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
	private int sbsCore$clampHungerRestored(int hungerRestored) {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return hungerRestored;
		}
		int room = LevelHunger.maxFood(player) - player.getFoodData().getFoodLevel();
		return Math.min(hungerRestored, Math.max(room, 0));
	}

	/** Превью насыщения: насыщение не бывает больше шкалы. */
	@ModifyVariable(
			method = "drawSaturationOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;FFLnet/minecraft/client/Minecraft;IIFI)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
	private float sbsCore$clampSaturationGained(float saturationGained) {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return saturationGained;
		}
		float room = LevelHunger.maxFood(player) - player.getFoodData().getSaturationLevel();
		return Math.min(saturationGained, Math.max(room, 0.0F));
	}

	/** Подложка истощения тянется на всю ширину 10 делений — ужимаем её до видимых. */
	@ModifyVariable(
			method = "drawExhaustionOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;FIIF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
	private float sbsCore$scaleExhaustion(float exhaustion) {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return exhaustion;
		}
		return exhaustion * LevelHunger.maxFood(player) / LevelHunger.VANILLA_MAX;
	}
}
