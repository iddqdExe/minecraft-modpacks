package io.github.iddqdexe.sbscore.eyes.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import static io.github.iddqdexe.sbscore.eyes.test.EyesGameTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

public class RecoveryGameTests {
	private static String installed(Ring ring, int slot) {
		var frame = ring.level.getBlockEntity(ring.slots.get(slot));
		return frame == null ? "" : frame.saveCustomOnly(ring.level.registryAccess()).getStringOr("eye_inside", "");
	}

	private static void preview(Ring ring, TestPlayer user, int slot, ItemStack price) {
		int before = price.getCount();
		user.setShiftKeyDown(true);
		user.overlay = null;
		ring.click(user, slot, price);
		ring.h.assertTrue(!ring.filled(slot) && price.getCount() == before, "Подсказка потратила око");
		ring.h.assertTrue(user.overlay != null && user.overlay.getContents() instanceof TranslatableContents hint
				&& hint.getKey().startsWith("hint.sbs_core.confirm") && hint.getArgs().length == 1,
				"Нет подтверждения с названием, сообщение " + user.overlay);
		var preview = user.overlay;
		user.gameMode.useItem(user, ring.level, price, MAIN_HAND);
		ring.h.assertTrue(preview == user.overlay && price.getCount() == before, "Пакет броска затёр подсказку");
	}

	@GameTest
	public void chooseAndConfirm(GameTestHelper h) {
		if (ACTIVE) try (var team = new Team(h)) {
			var ring = new Ring(h);
			var user = player(h);
			var price = new ItemStack(Items.ENDER_EYE, 3);
			team.set("cold_eye", 1);
			team.set("old_eye", 1);
			team.set("guardian_eye", 1);
			preview(ring, user, 0, price);
			ring.click(user, 0, price);
			h.assertValueEqual(installed(ring, 0), "guardian_eye", "Сначала обязательное око");
			preview(ring, user, 1, price);
			user.setShiftKeyDown(false);
			ring.click(user, 1, price);
			h.assertValueEqual(price.getCount(), 2, "Смена выбранного ока");
			user.setShiftKeyDown(true);
			ring.click(user, 1, price);
			h.assertValueEqual(installed(ring, 1), "old_eye", "Выбранное доступное око");
			h.assertValueEqual(price.getCount(), 1, "Цена двух восстановлений");
			ring.click(user, 2, eye("old_eye"));
			h.assertTrue(!ring.filled(2), "Повтор восстановленного ока");
		}
		h.succeed();
	}

	@GameTest
	public void recoveryRace(GameTestHelper h) {
		if (ACTIVE) try (var team = new Team(h)) {
			var ring = new Ring(h);
			var a = player(h);
			var b = player(h);
			var first = new ItemStack(Items.ENDER_EYE);
			var second = new ItemStack(Items.ENDER_EYE);
			team.set("old_eye", 1);
			preview(ring, a, 0, first);
			preview(ring, b, 1, second);
			ring.click(a, 0, first);
			ring.click(b, 1, second);
			h.assertTrue(first.isEmpty() && !second.isEmpty() && !ring.filled(1), "Одно око в двух гнёздах");
			team.set("cold_eye", 1);
			preview(ring, b, 1, second);
			team.set("cold_eye", 0);
			ring.click(b, 1, second);
			h.assertTrue(!second.isEmpty() && !ring.filled(1), "Отозванный флаг после подсказки");
			team.set("wither_eye", 1);
			preview(ring, b, 1, second);
			ring.level.removeBlock(ring.slots.getLast(), false);
			ring.click(b, 1, second);
			h.assertTrue(!second.isEmpty() && !ring.filled(1), "Разрушенное кольцо");
		}
		h.succeed();
	}

	@GameTest
	public void recoveryIsNotLoot(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			var price = new ItemStack(Items.ENDER_EYE, 2);
			team.set(REQUIRED, 1);
			preview(ring, user, 0, price);
			ring.click(user, 0, price);
			h.assertValueEqual(installed(ring, 0), REQUIRED, "Маркер Slider");
			var pos = ring.slots.getFirst();
			h.assertTrue(ring.level.getBlockState(pos).getDestroySpeed(ring.level, pos) < 0,
					"Восстановленное гнездо можно добыть в выживании");
			for (int i = 0; i < 2; i++) {
				user.setShiftKeyDown(i == 0);
				ring.click(user, 0, price);
				ring.click(user, 0, eye("old_eye"));
				ring.click(user, 0, ItemStack.EMPTY);
				h.assertValueEqual(installed(ring, 0), REQUIRED, "Замена вставленного глаза");
				h.assertValueEqual(price.getCount(), 1, "Повторная оплата");
			}
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()), 0, "Дубликат в инвентаре");
			h.assertTrue(ring.level.getEntitiesOfClass(ItemEntity.class, new AABB(ring.center).inflate(3),
					drop -> drop.getItem().is(eye(REQUIRED).getItem())).isEmpty(), "Извлечение восстановленного ока");
			for (int i = 1; i < 12; i++) ring.insert(user, i, eye(OTHERS.get(i - 1)));
			ring.assertPortal(true);
		}
		h.succeed();
	}
}
