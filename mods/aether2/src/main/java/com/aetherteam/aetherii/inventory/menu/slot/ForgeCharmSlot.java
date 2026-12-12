package com.aetherteam.aetherii.inventory.menu.slot;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.inventory.menu.ArkeniumForgeMenu;
import com.aetherteam.aetherii.item.components.Charms;
import com.aetherteam.aetherii.item.equipment.charms.CharmItem;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class ForgeCharmSlot extends Slot {
    private final ArkeniumForgeMenu menu;
    private final int charmIndex;
    private Charms.Type charmType;
    private Charms.Tier charmTier;

    public ForgeCharmSlot(ArkeniumForgeMenu menu, Container pending, int charmIndex, int x, int y) {
        super(pending, charmIndex, x, y);
        this.menu = menu;
        this.charmIndex = charmIndex;
    }

    @Override
    public ItemStack getItem() {
        var holder = Charms.getCharmHolderForItem(this.menu.getInput(), this.charmIndex);
        if (holder != null && !holder.getStack().isEmpty()) return holder.getStack().copy();
        return super.getItem();
    }

    @Override
    public void set(ItemStack stack) {
        // Client menu synchronization also sends the displayed, locked stack.
        super.set(this.isLocked(this.menu.getInput()) ? ItemStack.EMPTY : stack);
    }

    @Override
    public boolean isActive() {
        ItemStack input = this.menu.getInput();
        if (!input.isEmpty()) {
            Charms.CharmHolder charmHolder = Charms.getCharmHolderForItem(input, this.charmIndex);
            if (charmHolder != null) {
                this.charmType = charmHolder.getType();
                this.charmTier = charmHolder.getTier();
                return true;
            }
        } else {
            this.charmType = null;
            this.charmTier = null;
        }
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !this.isLocked(this.menu.getInput()) && this.isActive() && stack.getItem() instanceof CharmItem charmItem && charmItem.getType() == this.charmType && charmItem.getTier().getValue() <= this.charmTier.getValue();
    }

    @Override
    public boolean mayPickup(Player player) {
        return !this.isLocked(this.menu.getInput()) && this.isActive();
    }

    @Override
    public boolean allowModification(Player player) {
        return !this.isLocked(this.menu.getInput()) && this.isActive();
    }

    public boolean isLocked(ItemStack input) {
        var holder = Charms.getCharmHolderForItem(input, this.charmIndex);
        return holder != null && !holder.getStack().isEmpty();
    }

    public int getCharmIndex() {
        return this.charmIndex;
    }

    public Charms.Type getCharmType() {
        return this.charmType;
    }

    public Charms.Tier getCharmTier() {
        return this.charmTier;
    }

    @Nullable
    @Override
    public Identifier getNoItemIcon() {
        if (this.charmType != null && this.charmTier != null) {
            return Identifier.fromNamespaceAndPath(AetherII.MODID, "container/arkenium_forge/slot_" + this.charmType.name().toLowerCase(Locale.ROOT) + "_charm_" + this.charmTier.getValue());
        }
        return null;
    }
}
