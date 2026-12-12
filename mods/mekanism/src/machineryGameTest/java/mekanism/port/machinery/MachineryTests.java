package mekanism.port.machinery;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import mekanism.api.SerializationConstants;
import mekanism.api.event.MekanismTeleportEvent;
import mekanism.api.security.SecurityMode;
import mekanism.api.upgrade.UpgradeIds;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.proxy.AutomatedEnergyHandler;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.miner.MinerItemStackFilter;
import mekanism.common.inventory.container.TileContainerProvider;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.network.to_server.PacketEntityGuiInteract;
import mekanism.common.network.to_server.PacketEntityGuiInteract.GuiInteractionEntity;
import mekanism.common.network.to_server.PacketGuiInteract;
import mekanism.common.network.to_server.PacketGuiInteract.GuiInteraction;
import mekanism.common.network.to_server.PacketPortableTeleporterTeleport;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityChargepad;
import mekanism.common.tile.TileEntityTeleporter;
import mekanism.common.util.ItemAccessUtils;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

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
        test.assertValueEqual(miner.getRadius(), MekanismConfig.general.minerMaxRadius.get(), "Предел радиуса");
        miner.setRadiusFromPacket(3);
        test.assertValueEqual(miner.getTicksRequired(), MekanismConfig.general.minerTicksPerMine.get(), "Период добычи");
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
        test.startSequence().thenWaitUntil(() -> test.assertValueEqual(miner.getToMine(), 1, "Один блок по фильтру"))
              .thenIdle(4).thenExecute(() -> {
                  test.assertValueEqual(energy.getAmountAsLong(), tick - 1L, "Откат неполной оплаты тика");
                  test.assertTrue(actor.get() == null, "Добыча без энергии");
                  energy.setEnergy(energy.getCapacityAsLong(), null);
              }).thenWaitUntil(() -> test.assertTrue(owner.equals(actor.get()), "Владелец в событии Fabric"))
              .thenExecute(() -> {
                  test.assertTrue(level.getBlockState(target).is(Blocks.GOLD_BLOCK), "Запрет добычи");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.GOLD_BLOCK), 0L, "Лут при запрете");
                  test.assertValueEqual(energy.getAmountAsLong(), energy.getCapacityAsLong() - tick, "Цена рабочего тика при запрете");
                  miner.reset();
                  energy.setEnergy(energy.getCapacityAsLong(), null);
                  level.removeBlock(target, false);
                  level.setBlockAndUpdate(pos.north(2).below(), Blocks.GOLD_BLOCK.defaultBlockState());
                  miner.start();
              }).thenWaitUntil(() -> test.assertTrue(miner.missingStack.is(Items.DIRT), "Нет обязательной замены"))
              .thenExecute(() -> {
                  test.assertTrue(level.getBlockState(pos.north(2).below()).is(Blocks.GOLD_BLOCK), "Добыча без замены");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.GOLD_BLOCK), 0L, "Лут без замены");
                  energy.setEnergy(energy.getCapacityAsLong(), null);
                  miner.getInventorySlots().getFirst().setContents(ItemResource.of(Items.DIRT), 2, null);
              }).thenWaitUntil(() -> test.assertValueEqual(miner.getToMine(), 0, "Добыча завершена"))
              .thenIdle(5).thenExecute(() -> {
                  test.assertTrue(level.getBlockState(pos.north(2).below()).is(Blocks.DIRT), "Установка замены");
                  test.assertTrue(level.getBlockState(other).is(Blocks.IRON_BLOCK), "Чужой блок");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIRT), 1L, "Расход замены");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.GOLD_BLOCK), 1L, "Единственный дроп");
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
        test.assertValueEqual(robot.getOwnerUUID(), owner.getUUID(), "Владелец Robit");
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
            test.assertValueEqual(robot.getEnergyContainer().getAmountAsLong(), 1_000L, "Заряд Robit");
            test.assertValueEqual(count(robot.getInventorySlots(), Items.DIAMOND), 7L, "Подбор груза");
        }).thenExecute(() -> {
            test.assertTrue(stack.isRemoved() && chargepad.getEnergyContainer().isEmpty(), "Дубль груза или энергии");
            robot.hurtServer(level, level.damageSources().generic(), 0.5F);
            test.assertValueEqual(robot.getEnergyContainer().getAmountAsLong(), 500L, "Стоимость урона");
            test.assertValueEqual(robot.getHealth(), robot.getMaxHealth(), "Восстановление здоровья");
            robot.setPos(Vec3.atCenterOf(pad.east(4)));
            var cancel = new AtomicInteger();
            NeoForge.EVENT_BUS.addListener(MekanismTeleportEvent.Robit.class, event -> {
                if (event.getEntity() == robot && cancel.getAndIncrement() == 0) event.setCanceled(true);
            });
            var home = new PacketEntityGuiInteract(GuiInteractionEntity.GO_HOME, robot);
            home.handle(context(owner));
            test.assertValueEqual(cancel.get(), 1, "Событие возврата Robit");
            test.assertValueEqual(robot.blockPosition(), pad.east(4), "Отмена возврата");
            home.handle(context(owner));
            test.assertValueEqual(robot.blockPosition(), pad, "Возврат Robit");
            level.removeBlock(pad, false);
        }).thenWaitUntil(() -> test.assertTrue(robot.isRemoved(), "Потеря зарядной площадки"))
              .thenExecute(() -> {
                  var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pad).inflate(4));
                  test.assertValueEqual(drops.size(), 1, "Один Robit с грузом");
                  var item = drops.getFirst();
                  test.assertTrue(item.getItem().is(MekanismItems.ROBIT) && item.getItem().count() == 1, "Предмет Robit");
                  level.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.get().defaultBlockState());
                  item.discard();
                  var restored = deploy(test, owner, pad, item.getItem());
                  test.assertValueEqual(count(restored.getInventorySlots(), Items.DIAMOND), 7L, "Груз после установки");
                  test.assertValueEqual(restored.getEnergyContainer().getAmountAsLong(), 500L, "Остаток после установки");
                  test.assertValueEqual(restored.getSecurityMode(), SecurityMode.PRIVATE, "Защита после установки");
                  test.assertValueEqual(restored.getOwnerUUID(), owner.getUUID(), "Владелец после установки");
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
        // Заряженный выход мог бы сразу отправить груз назад без штатной защиты от повторного входа.
        dest.getEnergyContainer().setEnergy(650, null);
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
            test.assertValueEqual(calls.get(), 0, "Недостаточно энергии");
            test.assertValueEqual(energy.getAmountAsLong(), cost - 1L, "Откат оплаты");
            energy.setEnergy(1_000, null);
        }).thenWaitUntil(() -> test.assertValueEqual(calls.get(), 1, "Отмена в событии телепорта"))
              .thenExecute(() -> {
                  test.assertValueEqual(item.blockPosition(), from.above(), "Исход при отмене");
                  test.assertValueEqual(energy.getAmountAsLong(), 1_000L, "Возврат энергии при отмене");
              }).thenWaitUntil(() -> test.assertValueEqual(item.blockPosition(), to.above(), "Пункт назначения"))
              .thenIdle(8).thenExecute(() -> {
                  test.assertValueEqual(calls.get(), 2, "Нет повторной отправки");
                  test.assertValueEqual(energy.getAmountAsLong(), 1_000L - cost, "Расход источника");
                  test.assertValueEqual(dest.getEnergyContainer().getAmountAsLong(), 650L, "Расход приёмника");
                  test.assertValueEqual(item.blockPosition(), to.above(), "Повторный вход без выхода из рамы");
                  test.assertValueEqual(item.getItem().count(), 13, "Размер груза");
                  var area = new AABB(Vec3.atCenterOf(from), Vec3.atCenterOf(to)).inflate(3);
                  test.assertValueEqual(level.getEntitiesOfClass(ItemEntity.class, area).size(), 1, "Дубль");
                  level.removeBlock(to, false);
              }).thenIdle(3).thenExecute(() -> {
                  test.assertFalse(source.status.isReady(), "Осталась связь с разобранным телепортом");
                  test.assertValueEqual(source.getFrequency(FrequencyTypes.TELEPORTER).getActiveCoords().size(), 1, "Адреса");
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
            test.assertValueEqual(energy.insert(1_000, tx), 1_000, "Заряд переносного телепорта");
            tx.commit();
        }
        var events = new AtomicInteger();
        NeoForge.EVENT_BUS.addListener(MekanismTeleportEvent.PortableTeleporter.class, event -> {
            if (event.getEntity() == owner && events.incrementAndGet() == 1) event.setCanceled(true);
        });
        visitor.setItemInHand(hand, owner.getMainHandItem().copy());
        packet.handle(context(visitor));
        test.assertValueEqual(visitor.blockPosition(), start, "Чужая закрытая частота");
        test.assertValueEqual(Capabilities.ENERGY.getCapability(ItemAccessUtils.playerHandAccess(visitor, hand)).getAmountAsLong(), 1_000L,
              "Списан заряд при отказе");
        int cost = TileEntityTeleporter.calculateEnergyCost(owner, dest.getTileGlobalPos(), true);
        packet.handle(context(owner));
        test.assertValueEqual(events.get(), 1, "Отмена переносного телепорта");
        test.assertValueEqual(owner.blockPosition(), start, "Позиция после отмены");
        test.assertValueEqual(energy.getAmountAsLong(), 1_000L, "Заряд после отмены");
        packet.handle(context(owner));
        test.assertValueEqual(owner.blockPosition(), dest.getTeleporterTargetPos(), "Доставка владельца");
        test.assertValueEqual(energy.getAmountAsLong(), 1_000L - cost, "Цена переносного телепорта");
        dest.getFrequencyComponent().unsetFrequency(FrequencyTypes.TELEPORTER);
        owner.setPos(Vec3.atCenterOf(start));
        packet.handle(context(owner));
        test.assertValueEqual(owner.blockPosition(), start, "Связь потеряна");
        test.assertValueEqual(energy.getAmountAsLong(), 1_000L - cost, "Заряд после потери связи");

        var shared = new FrequencyIdentity("shared", SecurityMode.TRUSTED, owner.getUUID());
        dest.setFrequency(FrequencyTypes.TELEPORTER, shared, owner.getUUID());
        var security = dest.getSecurity().getFrequency();
        var trusted = new PacketPortableTeleporterTeleport(hand, shared);
        security.addTrusted(visitor.getUUID(), visitor.getPlainTextName());
        visitor.getMainHandItem().set(MekanismDataComponents.OWNER.get(), owner.getUUID());
        trusted.handle(context(visitor));
        test.assertValueEqual(visitor.blockPosition(), start, "Чужой предмет при доступной частоте");
        visitor.getMainHandItem().set(MekanismDataComponents.OWNER.get(), visitor.getUUID());
        trusted.handle(context(visitor));
        test.assertValueEqual(visitor.blockPosition(), dest.getTeleporterTargetPos(), "Доступ по списку доверия");
        security.removeTrusted(0);
        visitor.setPos(Vec3.atCenterOf(start));
        trusted.handle(context(visitor));
        test.assertValueEqual(visitor.blockPosition(), start, "Доступ после отзыва доверия");
        test.assertValueEqual(Capabilities.ENERGY.getCapability(ItemAccessUtils.playerHandAccess(visitor, hand)).getAmountAsLong(),
              1_000L - cost, "Списана стоимость только одной доставки");
        test.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 300)
    public void minerCargo(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(A);
        var target = pos.east(2).below();
        var owner = player(test, pos.north(2));
        var visitor = player(test, pos.south(2));
        var miner = miner(test, pos, owner.getUUID());
        var filter = new MinerItemStackFilter();
        filter.setItemType(ItemResource.of(Items.CHEST));
        miner.getFilterManager().trySetFilters(List.of(filter));
        world.setBlockAndUpdate(target, Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity) world.getBlockEntity(target);
        chest.setItem(0, new ItemStack(Items.LAPIS_LAZULI, 61));
        chest.setItem(1, new ItemStack(Items.LAPIS_LAZULI, 17));
        var provider = (TileContainerProvider) MekanismContainerTypes.DIGITAL_MINER.getProvider(
              MekanismBlocks.DIGITAL_MINER.get().getName(), miner, true);
        var start = new PacketGuiInteract(GuiInteraction.START_BUTTON, miner);
        visitor.containerMenu = provider.createMenu(1, visitor.getInventory(), visitor);
        start.handle(context(visitor));
        test.assertFalse(miner.isRunning(), "Чужой игрок запустил закрытый механизм");
        owner.containerMenu = provider.createMenu(2, owner.getInventory(), owner);
        new PacketGuiInteract(GuiInteraction.SILK_TOUCH_BUTTON, miner).handle(context(owner));
        test.assertTrue(miner.getSilkTouch(), "Владелец не включил шёлковое касание");
        int price = MekanismConfig.usage.digitalMiner.get() * MekanismConfig.general.minerSilkMultiplier.get();
        miner.energyContainer().setEnergy(3_200, null);
        start.handle(context(owner));
        test.assertTrue(miner.isRunning(), "Команда пуска владельца");
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.isEmptyBlock(target), "Сундук не добыт"))
              .thenIdle(5).thenExecute(() -> {
                  test.assertValueEqual(miner.energyContainer().getAmountAsLong(), 3_200L - price, "Множитель шёлкового касания");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.CHEST), 1L, "Один сундук");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.LAPIS_LAZULI), 78L, "Содержимое сундука");
                  test.assertFalse(miner.hasOverflow(), "Лишний буфер добычи");
                  test.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(4)).isEmpty(), "Дубль снаружи");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM)
    public void robitDamage(GameTestHelper test) {
        var world = test.getLevel();
        var pad = test.absolutePos(A);
        world.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.get().defaultBlockState());
        var max = MekanismConfig.gear.robitMaxEnergy;
        long previous = max.get();
        try {
            // При штатном лимите в 1 000 FE разница между уроном 1 и 2 незаметна.
            max.set(4_000L);
            var robot = deploy(test, player(test, pad.south(2)), pad, MekanismItems.ROBIT.asStack());
            var energy = robot.getEnergyContainer();
            energy.setEnergy(4_000, null);
            test.assertValueEqual(energy.getCapacityAsLong(), 4_000L, "Повышенная ёмкость из настроек");
            test.assertValueEqual(energy.getAmountAsLong(), 4_000L, "Заряд до урона");
            test.assertTrue(robot.hurtServer(world, world.damageSources().generic(), 2F), "Урон Robit");
            test.assertValueEqual(energy.getAmountAsLong(), 2_000L, "Расход за две единицы урона");
            test.assertValueEqual(robot.getHealth(), 1F, "Здоровье после урона");
        } finally {
            max.set(previous);
        }
        test.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 300)
    public void minerExperience(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(A);
        var target = pos.east(2).below();
        var user = player(test, pos.north(2));
        var miner = miner(test, pos, user.getUUID());
        var filter = new MinerItemStackFilter();
        filter.setItemType(ItemResource.of(Items.DIAMOND_ORE));
        miner.getFilterManager().trySetFilters(List.of(filter));
        var registry = world.registryAccess();
        var upgrade = registry.getOrThrow(UpgradeIds.XP_CONTAINMENT);
        test.assertValueEqual(miner.getComponent().addUpgrades(registry, upgrade, 1), 1, "Установка удержания опыта");
        test.assertTrue(miner.hasXpContainment(), "Механизм не видит улучшение");
        world.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        miner.energyContainer().setEnergy(3_200, null);
        miner.start();
        var area = new AABB(pos).inflate(5);
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.isEmptyBlock(target), "Добыча алмазной руды"))
              .thenExecute(() -> {
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIAMOND), 1L, "Один алмаз");
                  test.assertTrue(world.getEntitiesOfClass(ExperienceOrb.class, area).isEmpty(), "Опыт вне механизма");
                  int xp = miner.saveWithFullMetadata(registry).getIntOr(SerializationConstants.EXPERIENCE, 0);
                  System.out.println("Mekanism machinery diamond XP=" + xp);
                  test.assertTrue(xp >= 3 && xp <= 7, "Опыт алмазной руды вне диапазона 3–7, получено " + xp);
                  miner.popExperience(user);
                  miner.popExperience(user);
                  var orbs = world.getEntitiesOfClass(ExperienceOrb.class, area);
                  // Сферы одинакового номинала могут объединяться. Забираем все порции через игрока.
                  for (var orb : orbs) {
                      for (int i = 0; i < 7 && orb.isAlive(); i++) {
                          user.takeXpDelay = 0;
                          orb.playerTouch(user);
                      }
                      test.assertTrue(orb.isRemoved(), "Не весь опыт подобран");
                  }
                  test.assertValueEqual(user.totalExperience, xp, "Выдано один раз");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 300)
    public void minerSilkTouch(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(A);
        var target = pos.east(2).below();
        var miner = miner(test, pos, UUID.randomUUID());
        var filter = new MinerItemStackFilter();
        filter.setItemType(ItemResource.of(Items.DIAMOND_ORE));
        miner.getFilterManager().trySetFilters(List.of(filter));
        var registry = world.registryAccess();
        var upgrade = registry.getOrThrow(UpgradeIds.XP_CONTAINMENT);
        test.assertValueEqual(miner.getComponent().addUpgrades(registry, upgrade, 1), 1, "Установка удержания опыта");
        miner.toggleSilkTouch();
        world.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        miner.energyContainer().setEnergy(3_200, null);
        miner.start();
        var area = new AABB(pos).inflate(5);
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.isEmptyBlock(target), "Добыча с шёлковым касанием"))
              .thenExecute(() -> {
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIAMOND_ORE), 1L, "Один блок руды");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIAMOND), 0L, "Нет отдельного алмаза");
                  test.assertValueEqual(miner.saveWithFullMetadata(registry).getIntOr(SerializationConstants.EXPERIENCE, 0), 0,
                        "Повторный опыт с шёлковым касанием");
                  test.assertTrue(world.getEntitiesOfClass(ExperienceOrb.class, area).isEmpty(), "Опыт снаружи при шёлковом касании");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 300)
    public void minerPorts(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(A);
        var target = pos.east(2).below();
        var miner = miner(test, pos, UUID.randomUUID());
        for (var part : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
            if (!part.equals(pos)) {
                test.assertTrue(world.getBlockEntity(part) instanceof TileEntityBoundingBlock bound && bound.getMainTile() == miner,
                      "Потеряна связь части корпуса " + part);
            }
        }
        var filter = new MinerItemStackFilter();
        filter.setItemType(ItemResource.of(Items.REDSTONE_ORE));
        filter.replaceTarget = Items.DIRT;
        filter.requiresReplacement = true;
        miner.getFilterManager().trySetFilters(List.of(filter));
        var registry = world.registryAccess();
        test.assertValueEqual(miner.getComponent().addUpgrades(registry, registry.getOrThrow(UpgradeIds.XP_CONTAINMENT), 1),
              1, "Удержание опыта редстоуна");
        world.setBlockAndUpdate(target, Blocks.REDSTONE_ORE.defaultBlockState());

        var left = miner.getLeftSide();
        var back = miner.getOppositeDirection();
        var side = pos.relative(left);
        var out = pos.above().relative(back);
        var power = EnergyStorage.SIDED.find(world, side, left);
        var input = ItemStorage.SIDED.find(world, pos.above(), Direction.UP);
        var output = ItemStorage.SIDED.find(world, out, back);
        test.assertTrue(power != null && input != null && output != null, "Не найдены порты корпуса");
        test.assertTrue(EnergyStorage.SIDED.find(world, side, Direction.UP) == null, "Питание с закрытой стороны");
        test.assertTrue(ItemStorage.SIDED.find(world, pos.above(), back) == null, "Вход с закрытой стороны");
        var dirt = ItemVariant.of(Items.DIRT);
        var dust = ItemVariant.of(Items.REDSTONE);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            test.assertValueEqual(power.insert(600, tx), 600L, "Приём энергии через корпус");
            test.assertValueEqual(input.insert(dirt, 2, tx), 2L, "Пополнение замены");
            test.assertValueEqual(input.insert(dust, 1, tx), 0L, "Ввод постороннего предмета");
            tx.commit();
        }
        miner.start();
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.getBlockState(target).is(Blocks.DIRT), "Замена через порт"))
              .thenExecute(() -> {
                  long amount = count(miner.getInventorySlots(), Items.REDSTONE);
                  test.assertTrue(amount == 4 || amount == 5, "Добыча редстоуна " + amount);
                  int xp = miner.saveWithFullMetadata(registry).getIntOr(SerializationConstants.EXPERIENCE, 0);
                  test.assertTrue(xp >= 1 && xp <= 5, "Опыт редстоуна " + xp);
                  System.out.println("Mekanism machinery redstone=" + amount + ", XP=" + xp + ", FE=" + power.getAmount());
                  test.assertValueEqual(power.getAmount(), 600L - MekanismConfig.usage.digitalMiner.get(), "Расход через корпус");
                  try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                      test.assertValueEqual(output.extract(dust, 64, tx), amount, "Пробное извлечение добычи");
                  }
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.REDSTONE), amount, "Откат извлечения");
                  try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                      test.assertValueEqual(output.extract(dirt, 64, tx), 0L, "Извлечение запаса замены");
                      test.assertValueEqual(output.extract(dust, 64, tx), amount, "Выдача добычи");
                      tx.commit();
                  }
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.REDSTONE), 0L, "Дубль добычи");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIRT), 1L, "Запас после выдачи");
                  world.removeBlock(pos, false);
                  test.assertTrue(world.isEmptyBlock(side) && world.isEmptyBlock(out) && world.isEmptyBlock(pos.above()),
                        "После разборки остались порты");
                  test.assertTrue(EnergyStorage.SIDED.find(world, side, left) == null && ItemStorage.SIDED.find(world, out, back) == null,
                        "После разборки остались обработчики");
              }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 400)
    public void crossDimension(GameTestHelper test) {
        var world = test.getLevel();
        var nether = world.getServer().getLevel(Level.NETHER);
        var from = test.absolutePos(A);
        var to = BlockPos.containing(from.getX() / 8.0, 64, from.getZ() / 8.0);
        var chunk = ChunkPos.containing(to);
        nether.setChunkForced(chunk.x(), chunk.z(), true);
        nether.getChunk(to);
        var id = new FrequencyIdentity("nether", SecurityMode.PRIVATE, UUID.randomUUID());
        var source = gate(test, from, id);
        var capacity = MekanismConfig.storage.teleporter;
        long original = capacity.get();
        var item = new ItemEntity(world, from.getX() + 0.5, from.getY() + 1, from.getZ() + 0.5, new ItemStack(Items.QUARTZ, 9));
        item.setDeltaMovement(Vec3.ZERO);
        world.addFreshEntity(item);
        var energy = source.getEnergyContainer();
        energy.setEnergy(original, null);
        var cost = new AtomicInteger();
        test.startSequence().thenWaitUntil(() -> test.assertTrue(nether.areEntitiesActuallyLoadedAndTicking(chunk), "Чанк Незера"))
              .thenExecute(() -> {
                  nether.removeBlock(to.above(), false);
                  nether.removeBlock(to.above(2), false);
                  var dest = gate(test, nether, to, id);
                  cost.set(TileEntityTeleporter.calculateEnergyCost(item, dest.getTileGlobalPos(), false));
                  test.assertTrue(cost.get() >= MekanismConfig.usage.teleporterBase.get()
                        + MekanismConfig.usage.teleporterDimensionPenalty.get(), "Межмировая надбавка");
              }).thenIdle(4).thenExecute(() -> {
                  test.assertValueEqual(source.status, TileEntityTeleporter.TeleporterStatus.NOT_ENOUGH_ENERGY, "Штатного буфера недостаточно");
                  test.assertValueEqual(energy.getAmountAsLong(), original, "Списание при нехватке заряда");
                  test.assertTrue(world.getEntity(item.getUUID()) == item, "Исход при нехватке заряда");
                  capacity.set(5_000L);
                  energy.setEnergy(energy.getCapacityAsLong(), null);
              }).thenIdle(6).thenExecute(() -> {
                  try {
                      var delivered = nether.getEntity(item.getUUID());
                      test.assertTrue(world.getEntity(item.getUUID()) == null, "Осталась копия в обычном мире");
                      test.assertTrue(delivered instanceof ItemEntity, "Нет груза в Незере");
                      test.assertValueEqual(delivered.blockPosition(), to.above(), "Адрес в Незере");
                      test.assertTrue(ItemStack.matches(new ItemStack(Items.QUARTZ, 9), ((ItemEntity) delivered).getItem()), "Груз в Незере");
                      test.assertValueEqual(energy.getAmountAsLong(), 5_000L - cost.get(), "Оплата перехода");
                      System.out.println("Mekanism machinery Nether cost=" + cost.get() + " FE, quartz=9");
                      delivered.discard();
                  } finally {
                      capacity.set(original);
                      nether.removeBlock(to, false);
                      nether.setChunkForced(chunk.x(), chunk.z(), false);
                  }
              }).thenSucceed();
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
        test.assertValueEqual(dispatcher.execute("mek tp " + target.toShortString().replace(",", ""), admin), 1, "Команда tp");
        test.assertValueEqual(user.blockPosition(), target, "Позиция после tp");
        test.assertValueEqual(dispatcher.execute("mek tpop", admin), 1, "Команда tpop");
        test.assertValueEqual(user.blockPosition(), start, "Позиция после tpop");
        test.assertValueEqual(dispatcher.execute("mek chunk watch miner", admin), 1, "Наблюдение за чанком");
        test.assertValueEqual(dispatcher.execute("mek chunk unwatch", admin), 1, "Снятие наблюдения");
        test.assertValueEqual(dispatcher.execute("mek chunk unwatch", admin), 0, "Повторное снятие");
        test.succeed();
    }
}
