package io.github.iddqdexe.sbscore.block;

import io.github.iddqdexe.sbscore.SbsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Теги блоков сборки. Правила добычи идут с модом, запрет опыта дополняет датапак.
 */
public final class SbsBlockTags {
	public static final TagKey<Block> REQUIRES_TOOL =
			TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(SbsCore.MOD_ID, "requires_tool"));

	/**
	 * Блоки, которые при поломке не дают опыта, как с шёлковым касанием. В сборке — алмазная руда: она всегда
	 * падает блоком, и без этого «поставил — сломал» давало бы опыт без конца, в том числе буром Create.
	 */
	public static final TagKey<Block> NO_BLOCK_EXPERIENCE =
			TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(SbsCore.MOD_ID, "no_block_experience"));

	private SbsBlockTags() {
	}
}
