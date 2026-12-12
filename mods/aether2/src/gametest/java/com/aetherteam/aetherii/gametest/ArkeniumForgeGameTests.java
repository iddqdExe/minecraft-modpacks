package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.blockentity.ArkeniumForgeBlockEntity;
import com.aetherteam.aetherii.inventory.menu.ArkeniumForgeMenu;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.item.components.Charms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

public class ArkeniumForgeGameTests {
    private static ArkeniumForgeBlockEntity placeForge(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, AetherIIBlocks.ARKENIUM_FORGE.defaultBlockState());
        return (ArkeniumForgeBlockEntity) level.getBlockEntity(pos);
    }

    private static ItemStack tool(ItemStack charm) {
        var tool = new ItemStack(AetherIIItems.ZANITE_AXE);
        tool.set(AetherIIDataComponents.CHARMS, new Charms(
                new Charms.CharmHolder(Charms.Type.TOOL, Charms.Tier.ONE, charm),
                new Charms.CharmHolder(Charms.Type.TOOL)));
        return tool;
    }

    private static void reload(ArkeniumForgeBlockEntity forge) {
        var registries = forge.getLevel().registryAccess();
        var tag = forge.saveWithoutMetadata(registries);
        forge.clearContent();
        forge.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    private static void breakAndCount(GameTestHelper helper, BlockPos pos, int expectedLoose) {
        var level = helper.getLevel();
        helper.assertTrue(level.destroyBlock(pos, false), "Forge did not break");
        int tools = 0, embedded = 0, loose = 0;
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0))) {
            var stack = drop.getItem();
            if (stack.is(AetherIIItems.ZANITE_AXE)) {
                tools += stack.getCount();
                var holder = Charms.getCharmHolderForItem(stack, 0);
                if (holder != null && holder.getStack().is(AetherIIItems.CHARM_OF_EFFICIENCY_I)) {
                    embedded += holder.getStack().getCount();
                }
            }
            if (stack.is(AetherIIItems.CHARM_OF_EFFICIENCY_I)) helper.fail("Dropped a duplicate of the socketed charm");
            if (stack.is(AetherIIItems.CHARM_OF_REACH_I)) loose += stack.getCount();
        }
        helper.assertTrue(tools == 1 && embedded == 1, "Expected one tool with one socketed charm");
        helper.assertTrue(loose == expectedLoose, "Lost or duplicated a pending charm");
    }

    @GameTest
    public void breakAfterReloadDropsOneCharm(GameTestHelper helper) {
        var forge = placeForge(helper);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new ArkeniumForgeMenu(1, player.getInventory(), forge);
        menu.getSlot(0).set(tool(ItemStack.EMPTY));
        menu.getSlot(3).set(new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I));
        helper.assertTrue(menu.slotCharms(player), "Failed to socket charm");
        menu.removed(player);
        reload(forge);
        breakAndCount(helper, forge.getBlockPos(), 0);
        helper.succeed();
    }

    @GameTest
    public void legacyMirrorsDiscardedButLooseCharmsReturned(GameTestHelper helper) {
        var forge = placeForge(helper);
        var registries = helper.getLevel().registryAccess();
        var old = NonNullList.withSize(11, ItemStack.EMPTY);
        old.set(0, tool(new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I)));
        old.set(3, new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I));
        old.set(4, new ItemStack(AetherIIItems.CHARM_OF_REACH_I));
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ContainerHelper.saveAllItems(output, old);
        forge.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        reload(forge);
        breakAndCount(helper, forge.getBlockPos(), 1);
        helper.succeed();
    }

    @GameTest
    public void hopperOnlyExtractsTheTool(GameTestHelper helper) {
        var level = helper.getLevel();
        var forge = placeForge(helper);
        var below = forge.getBlockPos().below();
        level.setBlockAndUpdate(below, Blocks.HOPPER.defaultBlockState());
        var hopper = (HopperBlockEntity) level.getBlockEntity(below);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new ArkeniumForgeMenu(1, player.getInventory(), forge);
        menu.getSlot(0).set(tool(new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I)));
        reload(forge);
        helper.assertTrue(HopperBlockEntity.suckInItems(level, hopper), "Hopper could not extract the tool");
        helper.assertTrue(!HopperBlockEntity.suckInItems(level, hopper), "Hopper extracted a second copy of the charm");
        helper.assertTrue(!menu.getSlot(3).hasItem(), "Live menu kept a stale charm after hopper extraction");
        var holder = Charms.getCharmHolderForItem(hopper.getItem(0), 0);
        helper.assertTrue(holder != null && holder.getStack().is(AetherIIItems.CHARM_OF_EFFICIENCY_I), "Hopper lost the charm");
        helper.succeed();
    }

    @GameTest
    public void liveSlotsSurviveReopenAndRejectQuickMove(GameTestHelper helper) {
        var forge = placeForge(helper);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new ArkeniumForgeMenu(1, player.getInventory(), forge);
        menu.getSlot(0).set(tool(new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I)));
        menu.removed(player);
        var reopened = new ArkeniumForgeMenu(2, player.getInventory(), forge);
        var view = reopened.getSlot(3);
        helper.assertTrue(!view.mayPickup(player) && view.getItem().is(AetherIIItems.CHARM_OF_EFFICIENCY_I), "Missing locked charm");
        helper.assertTrue(reopened.quickMoveStack(player, 3).isEmpty(), "Quick move removed a locked charm");
        view.getItem().shrink(1);
        helper.assertTrue(view.hasItem(), "Slot exposed a mutable component stack");
        forge.setItem(0, tool(ItemStack.EMPTY));
        helper.assertTrue(!view.hasItem(), "Stale charm after input change");
        helper.succeed();
    }

    @GameTest
    public void closeReturnsOnlyPendingCharms(GameTestHelper helper) {
        var forge = placeForge(helper);
        var player = helper.makeMockServerPlayerInLevel();
        try {
            var inventory = player.getInventory();
            var menu = new ArkeniumForgeMenu(1, inventory, forge);
            menu.getSlot(0).set(tool(new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I)));
            menu.getSlot(4).set(new ItemStack(AetherIIItems.CHARM_OF_REACH_I));
            menu.removed(player);
            helper.assertTrue(inventory.countItem(AetherIIItems.CHARM_OF_REACH_I) == 1, "Pending charm not returned");
            helper.assertTrue(inventory.countItem(AetherIIItems.CHARM_OF_EFFICIENCY_I) == 0, "Returned a locked charm");
            var reopened = new ArkeniumForgeMenu(2, inventory, forge);
            helper.assertTrue(reopened.getSlot(3).hasItem() && !reopened.getSlot(4).hasItem(), "Wrong sockets after close");
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest
    public void renameAndSocketMarkForgeDirty(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var inventory = new SimpleContainer(11) {
            boolean dirty;
            @Override public void setChanged() { dirty = true; }
        };
        var menu = new ArkeniumForgeMenu(1, player.getInventory(), inventory);
        menu.getSlot(0).set(tool(ItemStack.EMPTY));
        inventory.dirty = false;
        helper.assertTrue(menu.setItemName("Axe") && inventory.dirty, "Rename did not mark forge dirty");
        var pending = new ItemStack(AetherIIItems.CHARM_OF_EFFICIENCY_I);
        menu.getSlot(3).set(pending);
        inventory.dirty = false;
        menu.replaceCharms(player, menu.getInput().copy(), false);
        helper.assertTrue(!inventory.dirty && menu.hasNewCharms(), "Preview committed a pending charm");
        helper.assertTrue(menu.slotCharms(player) && inventory.dirty, "Socketing did not mark forge dirty");
        var committed = Charms.getCharmHolderForItem(menu.getInput(), 0).getStack();
        helper.assertTrue(!menu.hasNewCharms() && committed != pending && committed.getCount() == 1,
                "Socketing retained a mutable pending stack");
        helper.succeed();
    }
}
