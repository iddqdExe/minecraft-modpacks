package io.github.iddqdexe.sbscore.enderite;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;

// Одно сообщение за открытие домны. В том числе если руду уже положила воронка.
public final class FurnaceHint implements ContainerListener {
	private final ServerPlayer player;
	private boolean shown;

	public FurnaceHint(ServerPlayer player) {
		this.player = player;
	}

	@Override
	public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
		if (!shown && slot == AbstractFurnaceMenu.INGREDIENT_SLOT && EnderiteGate.locked(stack, player.level())) {
			shown = true;
			player.sendSystemMessage(Component.translatable("hint.sbs_core.enderite"));
		}
	}

	@Override
	public void dataChanged(AbstractContainerMenu menu, int index, int value) {}
}
