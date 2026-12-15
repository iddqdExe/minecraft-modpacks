package io.github.iddqdexe.modpackscompat;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Применяет миксины совместимости, только когда установлены оба мода, между которыми они стыкуют.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
	private static final String MIXIN_PACKAGE = "io.github.iddqdexe.modpackscompat.mixin.";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (mixinClassName.startsWith(MIXIN_PACKAGE + "smithingprogression.")) {
			return isLoaded("smithing_progression") && isLoaded("notenoughanimations");
		}
		if (mixinClassName.startsWith(MIXIN_PACKAGE + "create.")) {
			return isLoaded("create") && isLoaded("aetherium");
		}
		if (mixinClassName.startsWith(MIXIN_PACKAGE + "aetherium.")) {
			return isVersion("aetherium", "0.1.4+mc26.3-fabric") && isVersion("sodium", "0.9.4+mc26.3");
		}
		return true;
	}

	private static boolean isVersion(String modId, String version) {
		return FabricLoader.getInstance().getModContainer(modId)
				.map(mod -> version.equals(mod.getMetadata().getVersion().getFriendlyString())).orElse(false);
	}

	private static boolean isLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
