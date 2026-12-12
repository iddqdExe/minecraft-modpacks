package io.github.iddqdexe.sbscore;

import io.github.iddqdexe.sbscore.bosses.WitherSkulls;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.IslandEquipment;
import io.github.iddqdexe.sbscore.eyes.SliderReward;
import io.github.iddqdexe.sbscore.item.SbsItems;
import io.github.iddqdexe.sbscore.loot.ChestLoot;
import io.github.iddqdexe.sbscore.portal.AetherGate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Правила сборки The Long Road, которые не сделать датапаком.
 */
public final class SbsCore implements ModInitializer {
	public static final String MOD_ID = "sbs_core";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SbsItems.register();
		AetherGate.register();
		if (EyeRule.ACTIVE) {
			SliderReward.register();
			IslandEquipment.register();
		}
		LootTableEvents.MODIFY_DROPS.register(ChestLoot::modifyDrops);
		LootTableEvents.MODIFY_DROPS.register(WitherSkulls::modifyDrops);
		LOGGER.info("Правила The Long Road подключены: лут сундуков, голод по уровню, алмазная пыль");
	}
}
