package io.github.iddqdexe.sbscore.mixin.client;

import io.github.iddqdexe.sbscore.SbsCore;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientLanguage.class)
abstract class ClientLanguageMixin {
	// В 26.3 PackRepository.discoverAvailable собирает TreeMap. Fabric 0.169 заново
	// вставляет скрытые пакеты по этой карте и теряет порядок fabric:resource_load_order.
	// Восстанавливаем его только для русского словаря, до пользовательских ресурспаков.
	@ModifyVariable(method = "appendFrom", at = @At("HEAD"), argsOnly = true)
	private static List<Resource> sbsCore$orderRussian(List<Resource> stack, String language) {
		if (!"ru_ru".equals(language) || stack.size() < 2) return stack;
		int core = -1;
		for (int i = 0; i < stack.size(); i++) {
			if (SbsCore.MOD_ID.equals(stack.get(i).sourcePackId())) core = i;
		}
		if (core < 0 || core == stack.size() - 1) return stack;

		// В Fabric 0.169 before перечисляет те пакеты, которые должны идти перед нами.
		var predecessors = FabricLoader.getInstance().getModContainer(SbsCore.MOD_ID).orElseThrow().getMetadata()
				.getCustomValue("fabric:resource_load_order").getAsObject().get("before").getAsArray();
		for (int i = stack.size() - 1; i > core; i--) {
			String id = stack.get(i).sourcePackId();
			for (var mod : predecessors) {
				if (id.equals(mod.getAsString())) {
					var ordered = new ArrayList<>(stack);
					ordered.add(i, ordered.remove(core));
					return ordered;
				}
			}
		}
		return stack;
	}
}
