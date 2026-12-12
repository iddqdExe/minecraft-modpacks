package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.inventory.menu.GuidebookEquipmentMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public class GuidebookGameTests {
    private static Player player(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2))));
        return player;
    }

    @GameTest
    public void loginDoesNotMutateQueuedDiscoveryPacket(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var type = AetherIIDataAttachments.GUIDEBOOK_DISCOVERY;
        var queued = player.getAttachedOrCreate(type);
        var readInNetty = queued.getBestiaryEntries().iterator();
        helper.assertTrue(!readInNetty.hasNext(), "Ожидается новый игрок");
        queued.login(player);
        queued.postTickUpdate(player);
        var published = player.getAttachedOrThrow(type);
        helper.assertTrue(published != queued && !published.getBestiaryEntries().isEmpty(), "Нет нового бестиария");
        helper.assertTrue(!readInNetty.hasNext() && queued.getEffectsEntries().isEmpty(),
                "Сервер изменил уже переданные в Netty списки открытий");
        helper.succeed();
    }

    @GameTest
    public void saddlebagRequiresLiveNearbyMoa(GameTestHelper helper) {
        var player = player(helper);
        var moa = helper.spawn(AetherIIEntityTypes.MOA, 2, 1, 3);
        var menu = new GuidebookEquipmentMenu(1, player.getInventory(), moa);
        helper.assertTrue(menu.getMoa() == moa && menu.stillValid(player), "Сумка недоступна рядом с Моа");
        player.setPos(player.position().add(16, 0, 0));
        helper.assertTrue(!menu.stillValid(player), "Игрок отошёл, но сумка Моа доступна");
        player.setPos(moa.position());
        moa.createInventory();
        helper.assertTrue(!menu.stillValid(player), "Меню держит заменённый инвентарь");
        var reopened = new GuidebookEquipmentMenu(2, player.getInventory(), moa);
        helper.assertTrue(reopened.stillValid(player), "Новая сумка не открылась");
        moa.discard();
        helper.assertTrue(!reopened.stillValid(player), "Можно забирать вещи у выгруженного Моа");
        helper.assertTrue(new GuidebookEquipmentMenu(3, player.getInventory()).stillValid(player), "Личное меню не открылось");
        helper.succeed();
    }

    @GameTest
    public void partialCraftInGuidebook(GameTestHelper helper) {
        checkPartialCraft(helper, false);
    }

    @GameTest
    public void partialCraftWithSaddlebag(GameTestHelper helper) {
        checkPartialCraft(helper, true);
    }

    private static void checkPartialCraft(GameTestHelper helper, boolean withMoa) {
        var player = player(helper);
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Items.STONE, 64));
        inventory.setItem(8, new ItemStack(Items.STICK, 63));
        var menu = withMoa
                ? new GuidebookEquipmentMenu(1, inventory, helper.spawn(AetherIIEntityTypes.MOA, 2, 1, 3))
                : new GuidebookEquipmentMenu(1, inventory);
        int result = withMoa ? 30 : 10;
        menu.getSlot(result + 1).set(new ItemStack(Items.OAK_PLANKS));
        menu.getSlot(result + 3).set(new ItemStack(Items.OAK_PLANKS));
        var output = menu.getSlot(result).getItem();
        helper.assertTrue(output.is(Items.STICK) && output.getCount() == 4, "Нет результата крафта палок");
        menu.quickMoveStack(player, result);
        helper.assertTrue(inventory.getItem(8).getCount() == 64, "Первая палка не попала в инвентарь");
        helper.assertTrue(!menu.getSlot(result + 1).hasItem() && !menu.getSlot(result + 3).hasItem(), "Остались ингредиенты");
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2));
        int count = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(Items.STICK)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 3, "После частичного переноса выпало палок: " + count);
        helper.succeed();
    }
}
