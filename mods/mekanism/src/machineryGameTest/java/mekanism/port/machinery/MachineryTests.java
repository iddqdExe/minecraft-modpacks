package mekanism.port.machinery;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import mekanism.api.event.MekanismTeleportEvent;
import mekanism.api.security.SecurityMode;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.proxy.AutomatedEnergyHandler;
import mekanism.common.config.MekanismConfig;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.network.to_server.PacketEntityGuiInteract;
import mekanism.common.network.to_server.PacketEntityGuiInteract.GuiInteractionEntity;
import mekanism.common.network.to_server.PacketPortableTeleporterTeleport;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.TileEntityChargepad;
import mekanism.common.tile.TileEntityTeleporter;
import mekanism.common.util.ItemAccessUtils;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static mekanism.port.machinery.MachineryRig.*;

public class MachineryTests {
    @GameTest(structure = ROOM, maxTicks = 400)
    public void filteredMining(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(A);
        var target = pos.east(2).below();
        var other = pos.west(2).below();
        var owner = UUID.randomUUID();
        var miner = miner(test, pos, owner);
        miner.setRadiusFromPacket(Integer.MAX_VALUE);
        test.assertValueEqual(MekanismConfig.general.minerMaxRadius.get(), miner.getRadius(), "Предел радиуса");
        miner.setRadiusFromPacket(3);
        test.assertValueEqual(MekanismConfig.general.minerTicksPerMine.get(), miner.getTicksRequired(), "Период добычи");
        level.setBlockAndUpdate(target, Blocks.GOLD_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(other, Blocks.IRON_BLOCK.defaultBlockState());
        var actor = new AtomicReference<UUID>();
        PlayerBlockBreakEvents.BEFORE.register((world, player, at, state, be) -> {
            if (at.equals(target)) {
                actor.set(player.getUUID());
                return false;
            }
            return true;
        });
        var energy = miner.energyContainer();
        int tick = MekanismConfig.usage.digitalMiner.get();
        energy.setEnergy(tick - 1, null);
        miner.start();
        test.startSequence().thenWaitUntil(() -> test.assertValueEqual(1, miner.getToMine(), "Один блок по фильтру"))
              .thenIdle(4).thenExecute(() -> {
                  test.assertValueEqual(tick - 1L, energy.getAmountAsLong(), "Откат неполной оплаты тика");
                  test.assertTrue(actor.get() == null, "Добыча без энергии");
                  energy.setEnergy(10_000, null);
              }).thenWaitUntil(() -> test.assertValueEqual(owner, actor.get(), "Владелец в событии Fabric"))
              .thenExecute(() -> {
                  test.assertTrue(level.getBlockState(target).is(Blocks.GOLD_BLOCK), "Запрет добычи");
                  test.assertValueEqual(0L, count(miner.getInventorySlots(), Items.GOLD_BLOCK), "Лут при запрете");
                  test.assertValueEqual(10_000L - tick, energy.getAmountAsLong(), "Цена рабочего тика при запрете");
                  miner.reset();
                  level.removeBlock(target, false);
                  level.setBlockAndUpdate(pos.north(2).below(), Blocks.GOLD_BLOCK.defaultBlockState());
                  miner.start();
              }).thenWaitUntil(() -> test.assertTrue(miner.missingStack.is(Items.DIRT), "Нет обязательной замены"))
              .thenExecute(() -> {
                  test.assertTrue(level.getBlockState(pos.north(2).below()).is(Blocks.GOLD_BLOCK), "Добыча без замены");
                  test.assertValueEqual(0L, count(miner.getInventorySlots(), Items.GOLD_BLOCK), "Лут без замены");
                  miner.getInventorySlots().getFirst().setContents(ItemResource.of(Items.DIRT), 2, null);
              }).thenWaitUntil(() -> test.assertValueEqual(0, miner.getToMine(), "Добыча завершена"))
              .thenIdle(5).thenExecute(() -> {
                  test.assertTrue(level.getBlockState(pos.north(2).below()).is(Blocks.DIRT), "Установка замены");
                  test.assertTrue(level.getBlockState(other).is(Blocks.IRON_BLOCK), "Чужой блок");
                  test.assertValueEqual(1L, count(miner.getInventorySlots(), Items.DIRT), "Расход замены");
                  test.assertValueEqual(1L, count(miner.getInventorySlots(), Items.GOLD_BLOCK), "Единственный дроп");
                  test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).isEmpty(), "Дроп в мире");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 240)
    public void robitCycle(GameTestHelper test) {
        var level = test.getLevel();
        var pad = test.absolutePos(A);
        var owner = player(test, pad.south(2));
        var visitor = player(test, pad.north(2));
        level.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.get().defaultBlockState());
        var chargepad = (TileEntityChargepad) level.getBlockEntity(pad);
        var robot = deploy(test, owner, pad, MekanismItems.ROBIT.asStack());
        test.assertValueEqual(owner.getUUID(), robot.getOwnerUUID(), "Владелец Robit");
        robot.setSecurityMode(SecurityMode.PRIVATE, null);
        var pickup = new PacketEntityGuiInteract(GuiInteractionEntity.PICKUP_DROPS, robot);
        pickup.handle(context(visitor));
        test.assertFalse(robot.getDropPickup(), "Чужой игрок включил подбор");
        pickup.handle(context(owner));
        test.assertTrue(robot.getDropPickup(), "Владелец не включил подбор");
        chargepad.getEnergyContainer().setEnergy(1_000, null);
        var stack = new ItemEntity(level, robot.getX(), robot.getY(), robot.getZ(), new ItemStack(Items.DIAMOND, 7));
        stack.setDeltaMovement(Vec3.ZERO);
        stack.setNoPickUpDelay();
        level.addFreshEntity(stack);
        test.startSequence().thenWaitUntil(() -> {
            test.assertValueEqual(1_000L, robot.getEnergyContainer().getAmountAsLong(), "Заряд Robit");
            test.assertValueEqual(7L, count(robot.getInventorySlots(), Items.DIAMOND), "Подбор груза");
        }).thenExecute(() -> {
            test.assertTrue(stack.isRemoved() && chargepad.getEnergyContainer().isEmpty(), "Дубль груза или энергии");
            robot.hurtServer(level, level.damageSources().generic(), 0.5F);
            test.assertValueEqual(500L, robot.getEnergyContainer().getAmountAsLong(), "Стоимость урона");
            test.assertValueEqual(robot.getMaxHealth(), robot.getHealth(), "Восстановление здоровья");
            robot.setPos(Vec3.atCenterOf(pad.east(4)));
            var cancel = new AtomicInteger();
            NeoForge.EVENT_BUS.addListener(MekanismTeleportEvent.Robit.class, event -> {
                if (event.getEntity() == robot && cancel.getAndIncrement() == 0) event.setCanceled(true);
            });
            var home = new PacketEntityGuiInteract(GuiInteractionEntity.GO_HOME, robot);
            home.handle(context(owner));
            test.assertValueEqual(1, cancel.get(), "Событие возврата Robit");
            test.assertValueEqual(pad.east(4), robot.blockPosition(), "Отмена возврата");
            home.handle(context(owner));
            test.assertValueEqual(pad, robot.blockPosition(), "Возврат Robit");
            level.removeBlock(pad, false);
        }).thenWaitUntil(() -> test.assertTrue(robot.isRemoved(), "Потеря зарядной площадки"))
              .thenExecute(() -> {
                  var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pad).inflate(4));
                  test.assertValueEqual(1, drops.size(), "Один Robit с грузом");
                  var item = drops.getFirst();
                  test.assertTrue(item.getItem().is(MekanismItems.ROBIT) && item.getItem().count() == 1, "Предмет Robit");
                  level.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.get().defaultBlockState());
                  item.discard();
                  var restored = deploy(test, owner, pad, item.getItem());
                  test.assertValueEqual(7L, count(restored.getInventorySlots(), Items.DIAMOND), "Груз после установки");
                  test.assertValueEqual(500L, restored.getEnergyContainer().getAmountAsLong(), "Остаток после установки");
                  test.assertValueEqual(SecurityMode.PRIVATE, restored.getSecurityMode(), "Защита после установки");
                  test.assertValueEqual(owner.getUUID(), restored.getOwnerUUID(), "Владелец после установки");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM)
    public void framedTeleport(GameTestHelper test) {
        var level = test.getLevel();
        var from = test.absolutePos(A);
        var to = test.absolutePos(B);
        var id = new FrequencyIdentity("pair", SecurityMode.PRIVATE, UUID.randomUUID());
        var source = gate(test, from, id);
        var dest = gate(test, to, id);
        var item = new ItemEntity(level, from.getX() + 0.5, from.getY() + 1, from.getZ() + 0.5, new ItemStack(Items.EMERALD, 13));
        item.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(item);
        var calls = new AtomicInteger();
        NeoForge.EVENT_BUS.addListener(MekanismTeleportEvent.Teleporter.class, event -> {
            if (event.getEntity() == item && calls.incrementAndGet() == 1) event.setCanceled(true);
        });
        var energy = source.getEnergyContainer();
        int cost = MekanismConfig.usage.teleporterBase.get() + (int) Math.round(
              MekanismConfig.usage.teleporterDistance.get() * Math.sqrt(item.distanceToSqr(to.getX(), to.getY(), to.getZ())));
        energy.setEnergy(cost - 1, null);
        test.startSequence().thenIdle(3).thenExecute(() -> {
            test.assertValueEqual(0, calls.get(), "Недостаточно энергии");
            test.assertValueEqual(cost - 1L, energy.getAmountAsLong(), "Откат оплаты");
            energy.setEnergy(1_000, null);
        }).thenWaitUntil(() -> test.assertValueEqual(1, calls.get(), "Отмена в событии телепорта"))
              .thenExecute(() -> {
                  test.assertValueEqual(from.above(), item.blockPosition(), "Исход при отмене");
                  test.assertValueEqual(1_000L, energy.getAmountAsLong(), "Возврат энергии при отмене");
              }).thenWaitUntil(() -> test.assertValueEqual(to.above(), item.blockPosition(), "Пункт назначения"))
              .thenIdle(8).thenExecute(() -> {
                  test.assertValueEqual(2, calls.get(), "Нет повторной отправки");
                  test.assertValueEqual(1_000L - cost, energy.getAmountAsLong(), "Расход источника");
                  test.assertTrue(dest.getEnergyContainer().isEmpty(), "Расход приёмника");
                  test.assertValueEqual(13, item.getItem().count(), "Размер груза");
                  var area = new AABB(Vec3.atCenterOf(from), Vec3.atCenterOf(to)).inflate(3);
                  test.assertValueEqual(1, level.getEntitiesOfClass(ItemEntity.class, area).size(), "Дубль");
                  level.removeBlock(to, false);
              }).thenIdle(3).thenExecute(() -> {
                  test.assertFalse(source.status.isReady(), "Осталась связь с разобранным телепортом");
                  test.assertValueEqual(1, source.getFrequency(FrequencyTypes.TELEPORTER).getActiveCoords().size(), "Адреса");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM)
    public void portableAccess(GameTestHelper test) {
        var start = test.absolutePos(A);
        var owner = player(test, start);
        var visitor = player(test, start);
        var id = new FrequencyIdentity("hand", SecurityMode.PRIVATE, owner.getUUID());
        var dest = gate(test, test.absolutePos(B), id);
        var hand = InteractionHand.MAIN_HAND;
        var packet = new PacketPortableTeleporterTeleport(hand, id);
        owner.setItemInHand(hand, MekanismItems.PORTABLE_TELEPORTER.asStack());
        var energy = AutomatedEnergyHandler.manual(Capabilities.ENERGY.getCapability(ItemAccessUtils.playerHandAccess(owner, hand)));
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(1_000, energy.insert(1_000, tx), "Заряд переносного телепорта");
            tx.commit();
        }
        var events = new AtomicInteger();
        NeoForge.EVENT_BUS.addListener(MekanismTeleportEvent.PortableTeleporter.class, event -> {
            if (event.getEntity() == owner && events.incrementAndGet() == 1) event.setCanceled(true);
        });
        visitor.setItemInHand(hand, owner.getMainHandItem().copy());
        packet.handle(context(visitor));
        test.assertValueEqual(start, visitor.blockPosition(), "Чужая закрытая частота");
        test.assertValueEqual(1_000L, Capabilities.ENERGY.getCapability(ItemAccessUtils.playerHandAccess(visitor, hand)).getAmountAsLong(),
              "Списан заряд при отказе");
        int cost = TileEntityTeleporter.calculateEnergyCost(owner, dest.getTileGlobalPos(), true);
        packet.handle(context(owner));
        test.assertValueEqual(1, events.get(), "Отмена переносного телепорта");
        test.assertValueEqual(start, owner.blockPosition(), "Позиция после отмены");
        test.assertValueEqual(1_000L, energy.getAmountAsLong(), "Заряд после отмены");
        packet.handle(context(owner));
        test.assertValueEqual(dest.getTeleporterTargetPos(), owner.blockPosition(), "Доставка владельца");
        test.assertValueEqual(1_000L - cost, energy.getAmountAsLong(), "Цена переносного телепорта");
        dest.getFrequencyComponent().unsetFrequency(FrequencyTypes.TELEPORTER);
        owner.setPos(Vec3.atCenterOf(start));
        packet.handle(context(owner));
        test.assertValueEqual(start, owner.blockPosition(), "Связь потеряна");
        test.assertValueEqual(1_000L - cost, energy.getAmountAsLong(), "Заряд после потери связи");
        test.succeed();
    }

    @GameTest(structure = ROOM)
    public void serverCommands(GameTestHelper test) throws Exception {
        var start = test.absolutePos(A);
        var target = test.absolutePos(B);
        var user = player(test, start);
        var dispatcher = test.getLevel().getServer().getCommands().getDispatcher();
        var normal = user.createCommandSourceStack();
        var admin = normal.withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS);
        var mek = dispatcher.getRoot().getChild("mek");
        for (String command : new String[]{"tp", "tpop", "chunk"}) {
            var node = mek.getChild(command);
            test.assertFalse(node.canUse(normal), "Разрешено без прав " + command);
            test.assertTrue(node.canUse(admin), "Запрещено администратору " + command);
        }
        test.assertValueEqual(1, dispatcher.execute("mek tp " + target.toShortString().replace(",", ""), admin), "Команда tp");
        test.assertValueEqual(target, user.blockPosition(), "Позиция после tp");
        test.assertValueEqual(1, dispatcher.execute("mek tpop", admin), "Команда tpop");
        test.assertValueEqual(start, user.blockPosition(), "Позиция после tpop");
        test.assertValueEqual(1, dispatcher.execute("mek chunk watch miner", admin), "Наблюдение за чанком");
        test.assertValueEqual(1, dispatcher.execute("mek chunk unwatch", admin), "Снятие наблюдения");
        test.assertValueEqual(0, dispatcher.execute("mek chunk unwatch", admin), "Повторное снятие");
        test.succeed();
    }
}
