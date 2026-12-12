package io.github.iddqdexe.sbscore.mixin.client;

import com.google.common.util.concurrent.MoreExecutors;
import com.mojang.renderpearl.api.device.GpuDevice;
import java.util.concurrent.Executor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
	// Одна очередь на пакет компиляции. Второй Executor завершает работу на потоке рендера.
	@ModifyVariable(method = "compilePipelines", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static Executor sbsCore$serializeStellarityPipelines(Executor background, GpuDevice device) {
		if ("Vulkan".equals(device.getDeviceInfo().backendName()) && FabricLoader.getInstance()
				.getModContainer("stellarity")
				.filter(mod -> "6.0.1".equals(mod.getMetadata().getVersion().getFriendlyString()))
				.isPresent()) {
			com.mojang.logging.LogUtils.getLogger().info("SBS Core: последовательная компиляция шейдеров Stellarity 6.0.1 на Vulkan");
			return MoreExecutors.newSequentialExecutor(background);
		}
		return background;
	}
}
