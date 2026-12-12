package io.github.iddqdexe.sbscore.enderite.mixin;

import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

// Не запускаем таймер и не записываем вечный отказ (-1). Тот же стек должен заработать после победы.
@Pseudo
@Mixin(targets = "com.zurrtum.create.content.kinetics.fan.processing.FanProcessing", remap = false)
abstract class FanProcessingMixin {
	private static final String FAN = "Lcom/zurrtum/create/content/kinetics/fan/processing/FanProcessingType;";
	private static final String STACK = "Lcom/zurrtum/create/content/kinetics/belt/transport/TransportedItemStack;";

	@Inject(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;" + FAN + ")Z",
			at = @At("HEAD"), cancellable = true)
	private static void sbs$loose(ItemEntity item, @Coerce Object type, CallbackInfoReturnable<Boolean> cir) {
		if (type instanceof EnderiteGate.Blasting && EnderiteGate.locked(item.getItem(), item.level())) {
			cir.setReturnValue(false);
		}
	}

	// Первый локальный результат — TransportedResult.doNothing(), до изменения processedBy.
	@Inject(method = "applyProcessing(" + STACK + "Lnet/minecraft/world/level/Level;" + FAN + ")"
			+ "Lcom/zurrtum/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;",
			at = @At(value = "FIELD", target = STACK + "processedBy:" + FAN, ordinal = 0),
			locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
	private static void sbs$belt(@Coerce Object stack, Level level, @Coerce Object type,
			CallbackInfoReturnable<Object> cir, @Coerce Object unchanged) {
		if (type instanceof EnderiteGate.Blasting && EnderiteGate.locked(((BeltStackAccess) stack).sbs$stack(), level)) {
			cir.setReturnValue(unchanged);
		}
	}
}
