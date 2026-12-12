package io.github.iddqdexe.sbscore.eyes;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

/** Настройка The Long Road для End Remastered 6.2.2. Ключ рецепта совпадает с ключом предмета. */
public final class EyeRule {
	public static final boolean ACTIVE = FabricLoader.getInstance().isModLoaded("endrem")
			&& FabricLoader.getInstance().isModLoaded("aether_ii");
	public static final Identifier REQUIRED = Identifier.parse("endrem:exotic_eye");

	private EyeRule() {}
}
