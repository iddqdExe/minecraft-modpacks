package io.github.iddqdexe.sbscore.bosses;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.scores.ScoreHolder;

/** Первые три убийства скелетов-иссушителей на весь мир дают по черепу для призыва Иссушителя. */
public final class WitherSkulls {
	private static final ScoreHolder ENABLED = ScoreHolder.forNameOnly("#enabled");
	private static final ScoreHolder SKULLS = ScoreHolder.forNameOnly("#wither_skulls");

	private WitherSkulls() {
	}

	public static void modifyDrops(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		if (!table.is(EntityTypes.WITHER_SKELETON.getDefaultLootTable().orElseThrow())) return;

		// Последний удар игрока (включая его стрелу). Одной недавней атаки или запроса /loot мало.
		if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof WitherSkeleton skeleton)
				|| !skeleton.isDeadOrDying()
				|| !(context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof ServerPlayer player)
				|| context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) != player
				|| context.getLevel().getServer().getPlayerList().getPlayer(player.getUUID()) != player) return;

		var board = context.getLevel().getScoreboard();
		var eyes = board.getObjective("tlr_eyes");
		if (eyes == null) return;
		var enabled = board.getPlayerScoreInfo(ENABLED, eyes);
		if (enabled == null || enabled.value() != 1) return;

		var kills = board.getOrCreatePlayerScore(SKULLS, eyes);
		if (kills.get() >= 3) return;
		kills.increment();
		// Естественный дроп тоже расходует одно из трёх убийств.
		if (drops.stream().noneMatch(stack -> stack.is(Items.WITHER_SKELETON_SKULL))) {
			drops.add(new ItemStack(Items.WITHER_SKELETON_SKULL));
		}
	}
}
