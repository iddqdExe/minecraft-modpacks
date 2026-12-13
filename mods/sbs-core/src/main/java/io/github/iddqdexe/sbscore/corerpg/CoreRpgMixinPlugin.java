package io.github.iddqdexe.sbscore.corerpg;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** У новой версии Core RPG может быть свой порядок очистки областей клика. */
public final class CoreRpgMixinPlugin implements IMixinConfigPlugin {
	private static final String SUPPORTED = "1.0.2";
	private boolean enabled;

	@Override
	public void onLoad(String mixinPackage) {
		String version = FabricLoader.getInstance().getModContainer("corerpg_quests")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("не установлен");
		enabled = SUPPORTED.equals(version);
		if (!enabled) {
			LoggerFactory.getLogger("sbs_core").warn(
					"Core RPG - Quests Engine {}. Исправление кликов в партии и редакторе фильтров отключено, нужна версия {}.",
					version, SUPPORTED);
		}
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return enabled;
	}

	@Override public String getRefMapperConfig() { return null; }
	@Override public void acceptTargets(Set<String> mine, Set<String> others) {}
	@Override public List<String> getMixins() { return null; }
	@Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
	@Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
