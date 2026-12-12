package com.aetherteam.aetherii.blockentity;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.block.utility.ArkeniumForgeBlock;
import com.aetherteam.aetherii.inventory.menu.ArkeniumForgeMenu;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.item.components.Charms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.StackedContentsCompatible;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ArkeniumForgeBlockEntity extends BaseContainerBlockEntity implements StackedContentsCompatible {
    public static final int INVENTORY_SIZE = 3;
    protected NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final NonNullList<ItemStack> legacyReturns = NonNullList.create();

    public ArkeniumForgeBlockEntity(BlockPos pos, BlockState blockState) {
        super(AetherIIBlockEntityTypes.ARKENIUM_FORGE, pos, blockState);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("menu." + AetherII.MODID + ".arkenium_forge");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        ArkeniumForgeMenu menu = new ArkeniumForgeMenu(containerId, inventory, this);
        menu.registerUpdater(input -> {
            this.setItem(0, input);
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        });
        return menu;
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        // Old saves mixed real pending items with copies of already socketed charms.
        var saved = NonNullList.withSize(11, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, saved);
        this.items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < INVENTORY_SIZE; i++) this.items.set(i, saved.get(i));

        this.legacyReturns.clear();
        input.read("LegacyReturns", ItemStack.CODEC.listOf()).ifPresent(this.legacyReturns::addAll);
        for (int i = INVENTORY_SIZE; i < saved.size(); i++) {
            var stack = saved.get(i);
            if (stack.isEmpty()) continue;
            var holder = Charms.getCharmHolderForItem(saved.get(0), i - INVENTORY_SIZE);
            if (holder == null || !ItemStack.matches(holder.getStack(), stack)) this.legacyReturns.add(stack);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        if (!this.legacyReturns.isEmpty()) {
            output.store("LegacyReturns", ItemStack.CODEC.listOf(), this.legacyReturns);
        }
    }

    // Chunks may be saved or the block broken before the first server tick.
    private void returnLegacyItems() {
        if (!this.legacyReturns.isEmpty() && this.level != null && !this.level.isClientSide()) {
            Containers.dropContents(this.level, this.worldPosition, this.legacyReturns);
            this.legacyReturns.clear();
            this.setChanged();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        this.returnLegacyItems();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag;
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), AetherII.LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            this.saveAdditional(output);
            tag = output.buildResult();
        }
        return tag;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArkeniumForgeBlockEntity blockEntity) {
        blockEntity.returnLegacyItems();
        boolean changed = false;
        boolean isCharged = blockEntity.getItem(2).is(AetherIIItems.CORROBONITE_CRYSTAL);

        if (state.getValue(ArkeniumForgeBlock.CHARGED) != isCharged) {
            changed = true;
            state = state.setValue(ArkeniumForgeBlock.CHARGED, isCharged);
            level.setBlock(pos, state, 1 | 2);
        }

        if (changed) {
            setChanged(level, pos, state);
        }
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (!itemstack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int index) {
        return this.items.get(index);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        return ContainerHelper.removeItem(this.items, index, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        return ContainerHelper.takeItem(this.items, index);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        ItemStack itemstack = this.items.get(index);
        boolean flag = !stack.isEmpty() && ItemStack.isSameItemSameComponents(itemstack, stack);
        this.items.set(index, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }

        if (index == 0 && !flag) {
            this.setChanged();
            if (this.getLevel() != null) {
                this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 1 | 2);
            }
        }
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.legacyReturns.clear();
    }

    @Override
    public void fillStackedContents(StackedItemContents contents) {
        for (ItemStack itemstack : this.items) {
            contents.accountStack(itemstack);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
