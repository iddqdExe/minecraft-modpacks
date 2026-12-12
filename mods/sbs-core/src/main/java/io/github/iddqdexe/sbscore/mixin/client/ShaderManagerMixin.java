package io.github.iddqdexe.sbscore.mixin.client;

import com.google.common.util.concurrent.MoreExecutors;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.concurrent.Executor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
	// В 26.3 reload дважды вызывает compilePipelines — для обязательных и дополнительных
	// программ. Им нужна одна очередь на перезагрузку. Исполнитель рендера остаётся прежним.
	@ModifyVariable(method = "reload", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Executor sbsCore$serializeStellarityPipelines(Executor background) {
		if ("Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName()) && FabricLoader.getInstance()
				.getModContainer("stellarity")
				.filter(mod -> "6.0.1".equals(mod.getMetadata().getVersion().getFriendlyString()))
				.isPresent()) {
			com.mojang.logging.LogUtils.getLogger().info("SBS Core: последовательная компиляция шейдеров Stellarity 6.0.1 на Vulkan");
			return MoreExecutors.newSequentialExecutor(background);
		}
		return background;
	}
}
