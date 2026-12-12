package com.aetherteam.aetherii.inventory.menu;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.advancement.trigger.AetherIIAdvancementTriggers;
import com.aetherteam.aetherii.api.ItemReinforcement;
import com.aetherteam.aetherii.blockentity.ArkeniumForgeBlockEntity;
import com.aetherteam.aetherii.data.resources.registries.AetherIIItemReinforcements;
import com.aetherteam.aetherii.inventory.menu.slot.ForgeCharmSlot;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.item.components.Charms;
import com.aetherteam.aetherii.item.components.ReinforcementTier;
import com.aetherteam.aetherii.item.equipment.charms.CharmItem;
import com.aetherteam.aetherii.network.packet.clientbound.ForgeSoundPacket;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.function.Consumer;

public class ArkeniumForgeMenu extends AbstractContainerMenu {
    public static final Identifier SLOT_PRIMARY = Identifier.fromNamespaceAndPath(AetherII.MODID, "container/arkenium_forge/slot_primary");
    public static final Identifier SLOT_SECONDARY = Identifier.fromNamespaceAndPath(AetherII.MODID, "container/arkenium_forge/slot_secondary");
    private final Container container;
    private final Player owner;
    private ItemStack pendingInput = ItemStack.EMPTY;
    private final SimpleContainer pending = new SimpleContainer(8) {
        @Override
        public void setItem(int slot, ItemStack stack) {
            if (!stack.isEmpty() && this.isEmpty()) pendingInput = getInput();
            super.setItem(slot, stack);
        }
    };
    @Nullable
    private String itemName;
    private Consumer<ItemStack> inputUpdater = (input) -> {};

    public ArkeniumForgeMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(ArkeniumForgeBlockEntity.INVENTORY_SIZE));
    }

    public ArkeniumForgeMenu(int containerId, Inventory playerInventory, Container container) {
        super(AetherIIMenuTypes.ARKENIUM_FORGE, containerId);
        this.container = container;
        this.owner = playerInventory.player;

        this.addSlot(new Slot(this.container, 0, 29, 65) {
            @Override
            public void onTake(Player player, ItemStack stack) {
                ArkeniumForgeMenu.this.clearContainer(player, pending);
                super.onTake(player, stack);
            }
        });

        this.addSlot(new Slot(this.container, 1, 69, 153) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ArkeniumForgeMenu.this.isPrimaryMaterial(stack);
            }

            @Override
            public Identifier getNoItemIcon() {
                return SLOT_PRIMARY;
            }
        });
        this.addSlot(new Slot(this.container, 2, 91, 153) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ArkeniumForgeMenu.this.isSecondaryMaterial(stack);
            }

            @Override
            public Identifier getNoItemIcon() {
                return SLOT_SECONDARY;
            }
        });

        int index = 0;
        for (int j = 0; j < 4; j++) {
            for (int i = 0; i < 2; i++) {
                this.addSlot(new ForgeCharmSlot(this, this.pending, index, 54 + (52 * i), 39 + (17 * j)));
                index++;
            }
        }

        this.addStandardInventorySlots(playerInventory, 8, 173);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.pending);
    }

    @Override
    public void broadcastChanges() {
        this.returnStaleCharms();
        super.broadcastChanges();
    }

    // Another viewer or a hopper can change the input without calling our slot's onTake.
    private void returnStaleCharms() {
        if (!(this.owner instanceof ServerPlayer) || this.pending.isEmpty()) return;
        for (int i = 0; i < this.pending.getContainerSize(); i++) {
            var stack = this.pending.getItem(i);
            if (!stack.isEmpty() && (this.pendingInput != this.getInput() || !this.getSlot(3 + i).mayPlace(stack))) {
                this.clearContainer(this.owner, this.pending);
                return;
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack itemStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem() && slot.mayPickup(player)) {
            ItemStack slotStack = slot.getItem();
            itemStack = slotStack.copy();
            if (slotIndex > 10) {
                if (this.isPrimaryMaterial(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 1, 2, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (this.isSecondaryMaterial(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 2, 3, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (this.isCharm(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 3, 11, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotIndex >= 11 && slotIndex < 47) {
                    if (!this.moveItemStackTo(slotStack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotIndex >= 11 && slotIndex < 38) {
                    if (!this.moveItemStackTo(slotStack, 38, 47, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotIndex >= 38 && slotIndex < 47 && !this.moveItemStackTo(slotStack, 11, 38, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(slotStack, 11, 47, false)) {
                return ItemStack.EMPTY;
            }
            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (slotStack.getCount() == itemStack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, slotStack);
        }
        return itemStack;
    }

    public boolean upgradeItem(RegistryAccess registryAccess, ReinforcementTier target) {
        ItemStack input = this.getInput();
        if (target == null || input.isEmpty()) return false;
        int tier = target.getTierNumber();
        var reinforcement = AetherIIItemReinforcements.get(registryAccess, input);
        if (reinforcement == null || !canPay(reinforcement, tier)) return false;

        int primary = ReinforcementTier.getPrimaryCostForTier(registryAccess, input, tier);
        int secondary = ReinforcementTier.getSecondaryCostForTier(registryAccess, input, tier);
        this.returnStaleCharms();
        var upgraded = reinforcement.modify(input, tier).copy();
        this.getPrimaryMaterial().shrink(primary);
        this.getSecondaryMaterial().shrink(secondary);
        this.inputUpdater.accept(upgraded);
        this.pendingInput = this.getInput();
        this.container.setChanged();
        return true;
    }

    // Запрос клиента может запоздать или пропустить несколько уровней. Проверяем каждый шаг до списания.
    private boolean canPay(ItemReinforcement reinforcement, int target) {
        var current = this.getInput().get(AetherIIDataComponents.REINFORCEMENT_TIER);
        int start = current == null ? 0 : current.getTierNumber();
        if (target <= start || target > reinforcement.upgrades().length) return false;
        var primary = this.getPrimaryMaterial();
        var secondary = this.getSecondaryMaterial();
        int remainingPrimary = primary.getCount();
        int remainingSecondary = secondary.getCount();
        for (int i = start; i < target; i++) {
            var cost = reinforcement.upgrades()[i].cost();
            if (!primary.is(cost.primaryCost().item())) return false;
            remainingPrimary -= cost.primaryCost().count();
            if (cost.secondaryCost().isPresent()) {
                var extra = cost.secondaryCost().get();
                if (!secondary.is(extra.item())) return false;
                remainingSecondary -= extra.count();
            }
            if (remainingPrimary < 0 || remainingSecondary < 0) return false;
        }
        return true;
    }

    public boolean slotCharms(Player player) {
        return this.replaceCharms(player, this.getInput(), true);
    }

    public boolean replaceCharms(Player player, ItemStack stack, boolean lock) {
        if (lock) this.returnStaleCharms();
        var holders = Charms.getCharmsForItem(stack);
        if (holders == null || this.pending.isEmpty()) return false;
        var updated = new ArrayList<>(holders);
        boolean changed = false;
        for (int i = 0; i < holders.size(); i++) {
            var holder = holders.get(i);
            var charm = this.pending.getItem(i);
            if (!holder.getStack().isEmpty() || charm.isEmpty() || !this.getSlot(3 + i).mayPlace(charm)) continue;
            updated.set(i, new Charms.CharmHolder(holder, charm.copy()));
            changed = true;
            if (lock) {
                this.pending.removeItemNoUpdate(i);
                if (player instanceof ServerPlayer serverPlayer) {
                    AetherIIAdvancementTriggers.FORGING_CHARM.trigger(serverPlayer, charm);
                }
            }
        }
        if (!changed) return false;
        stack.set(AetherIIDataComponents.CHARMS, new Charms(updated));
        if (lock) this.container.setChanged();
        return true;
    }

    public boolean setItemName(String itemName) {
        String s = validateName(itemName);
        if (s != null && !s.equals(this.itemName)) {
            this.itemName = s;
            if (this.getSlot(0).hasItem()) {
                ItemStack itemstack = this.getSlot(0).getItem();
                if (StringUtil.isBlank(s)) {
                    itemstack.remove(DataComponents.CUSTOM_NAME);
                } else {
                    itemstack.set(DataComponents.CUSTOM_NAME, Component.literal(s));
                }
                this.container.setChanged();
            }
            return true;
        } else {
            return false;
        }
    }

    public void playSound() {
        if (this.container instanceof ArkeniumForgeBlockEntity blockEntity) {
            if (blockEntity.getLevel() instanceof ServerLevel serverLevel) {
                ForgeSoundPacket packet = new ForgeSoundPacket(blockEntity.getBlockPos());
                for (ServerPlayer player : PlayerLookup.tracking(serverLevel, blockEntity.getBlockPos())) {
                    ServerPlayNetworking.send(player, packet);
                }
            }
        }
    }

    @Nullable
    private static String validateName(String itemName) {
        String s = StringUtil.filterText(itemName);
        return s.length() <= 50 ? s : null;
    }

    public ItemStack getInput() {
        return this.container.getItem(0);
    }

    public ItemStack getPrimaryMaterial() {
        return this.container.getItem(1);
    }

    public ItemStack getSecondaryMaterial() {
        return this.container.getItem(2);
    }

    public boolean isPrimaryMaterial(ItemStack material) {
        return material.is(AetherIITags.Items.FORGE_PRIMARY_MATERIAL);
    }

    public boolean isSecondaryMaterial(ItemStack material) {
        return material.is(AetherIITags.Items.FORGE_SECONDARY_MATERIAL);
    }

    public boolean isCharm(ItemStack itemStack) {
        return itemStack.getItem() instanceof CharmItem;
    }

    public int getTierForMaterials(RegistryAccess registryAccess) {
        var reinforcement = AetherIIItemReinforcements.get(registryAccess, this.getInput());
        if (reinforcement != null) {
            for (int tier = reinforcement.upgrades().length; tier > 0; tier--) {
                if (canPay(reinforcement, tier)) return tier;
            }
        }
        return -1;
    }

    public boolean hasNewCharms() {
        for (Slot slot : this.slots) {
            if (slot instanceof ForgeCharmSlot charmSlot && !charmSlot.isLocked(this.getInput()) && !charmSlot.getItem().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public void registerUpdater(Consumer<ItemStack> updater) {
        this.inputUpdater = updater;
    }
}
