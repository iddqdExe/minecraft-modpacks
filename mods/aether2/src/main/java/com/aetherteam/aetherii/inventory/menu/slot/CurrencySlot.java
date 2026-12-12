package com.aetherteam.aetherii.inventory.menu.slot;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.attachment.player.CurrencyAttachment;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CurrencySlot extends Slot {
    private final Player owner;

    public CurrencySlot(Player owner, int x, int y) {
        super(new SimpleContainer(1), 0, x, y);
        this.owner = owner;
    }

    private CurrencyAttachment wallet() {
        // Fabric заменяет attachment после синхронизации, в открытом меню нельзя хранить старую копию.
        return this.owner.getAttachedOrCreate(AetherIIDataAttachments.CURRENCY);
    }

    public int getAmount() {
        return wallet().getAmount();
    }

    public void setAmount(int amount) {
        wallet().setAmount(amount);
    }

    @Override
    public boolean mayPlace(ItemStack itemStack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public boolean isFake() {
        return true;
    }
}
