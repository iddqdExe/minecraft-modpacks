package io.github.iddqdexe.sbscore.portal;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

// Пропускаем весь конфиг до поиска классов Aether. В сборке без Mekanism не меняем даже байткод порта.
public final class PortalMixinPlugin implements IMixinConfigPlugin {
	static boolean enabled() {
		var loader = FabricLoader.getInstance();
		return loader.isModLoaded("aether_ii") && loader.isModLoaded("mekanism");
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return enabled();
	}

	@Override public void onLoad(String mixinPackage) {}
	@Override public String getRefMapperConfig() { return null; }
	@Override public void acceptTargets(Set<String> mine, Set<String> others) {}
	@Override public List<String> getMixins() { return null; }
	@Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
	@Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
