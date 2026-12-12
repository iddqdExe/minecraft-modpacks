package mekanism.port.tests;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.chemical.ChemicalIds;
import mekanism.common.Mekanism;
import mekanism.common.base.KeySync;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.proxy.AutomatedEnergyHandler;
import mekanism.common.component.containers.type.ContainerType;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.lib.radiation.RadiationManager;
import mekanism.common.network.to_server.PacketKey;
import mekanism.common.registration.impl.ModuleRegistryObject;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismDamageTypes;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismItems;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.ChemicalUtils;
import mekanism.common.util.ItemAccessUtils;
import mekanism.port.bus.api.EventPriority;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.entity.EntityInvulnerabilityCheckEvent;
import mekanism.port.neo.event.entity.living.LivingFallEvent;
import mekanism.port.neo.event.entity.living.LivingIncomingDamageEvent;
import mekanism.port.neo.event.entity.player.PlayerEvent.BreakSpeed;
import mekanism.port.neo.event.entity.player.PlayerInteractEvent.RightClickBlock;
import mekanism.port.neo.event.tick.EntityTickEvent;
import mekanism.port.neo.event.tick.PlayerTickEvent;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.entity.EquipmentSlot.*;

public class GameplayTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final List<LivingEntity> updates = new ArrayList<>();
    private static boolean watching;

    public static void recordUpdate(LivingEntity entity) {
        if (watching) updates.add(entity);
    }

    private static ServerPlayer player(GameTestHelper test) {
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(test.absolutePos(POS).north()));
        return player;
    }

    private static int energy(LivingEntity entity, EquipmentSlot slot) {
        return Capabilities.ENERGY.getCapability(ItemAccessUtils.forEntitySlot(entity, slot)).getAmountAsInt();
    }

    private static ItemStack install(GameTestHelper test, ItemStack stack, ModuleRegistryObject<?> module) {
        return install(test, stack, module, 1);
    }

    private static ItemStack install(GameTestHelper test, ItemStack stack, ModuleRegistryObject<?> module, int count) {
        var container = ModuleHelper.get().getModuleContainer(stack);
        try (var tx = Transaction.openRoot()) {
            int added = container.addModule(test.getLevel().registryAccess(), ItemAccess.forStack(stack), module, count, tx);
            test.assertValueEqual(added, count, "Установка модуля");
            tx.commit();
        }
        return stack;
    }

    @GameTest
    public void exposure(GameTestHelper test) {
        var mount = test.spawn(EntityTypes.COW, POS);
        var passenger = test.spawn(EntityTypes.CHICKEN, POS);
        test.assertTrue(passenger.startRiding(mount, true, false), "Посадка пассажира");
        var dose = Capabilities.RADIATION_ENTITY.getCapability(mount, null);
        dose.set(0.001);
        watching = true;
        try {
            test.getLevel().tickNonPassenger(mount);
            test.assertValueEqual(updates, List.of(mount, passenger), "Обновление дозы ровно раз после каждого тика");
            test.assertTrue(dose.getRadiation() > 0 && dose.getRadiation() <= 0.001, "Доза на сущности");
        } finally {
            watching = false;
            updates.clear();
        }
        double initial = dose.getRadiation();
        mount.setItemSlot(CHEST, new ItemStack(MekanismItems.HAZMAT_GOWN.get()));
        RadiationManager.get().radiate(mount, 0.001);
        test.assertTrue(Math.abs(dose.getRadiation() - initial - 0.0006) < 1E-12, "Халат задержал 40% дозы");
        mount.setItemSlot(HEAD, new ItemStack(MekanismItems.HAZMAT_MASK.get()));
        mount.setItemSlot(LEGS, new ItemStack(MekanismItems.HAZMAT_PANTS.get()));
        mount.setItemSlot(FEET, new ItemStack(MekanismItems.HAZMAT_BOOTS.get()));
        double protectedDose = dose.getRadiation();
        RadiationManager.get().radiate(mount, 0.001);
        test.assertValueEqual(dose.getRadiation(), protectedDose, "В полном комплекте доза не растёт");

        // Игрок уже обслуживается через PlayerTickEvent.Post в конце тика мира.
        var player = test.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(test.absolutePos(POS)));
        int[] ticks = new int[2];
        NeoForge.EVENT_BUS.addListener(EntityTickEvent.Post.class, event -> {
            if (event.getEntity() == player) ticks[0]++;
        });
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() == player) ticks[1]++;
        });
        watching = true;
        test.runAfterDelay(4, () -> {
            try {
                test.assertTrue(ticks[0] > 0 && ticks[1] > 0, "Обе подписки увидели игрока");
                test.assertValueEqual(updates.stream().filter(entity -> entity == player).count(), (long) ticks[1],
                        "Одно обновление дозы игрока за тик мира");
            } finally {
                watching = false;
                updates.clear();
                test.getLevel().getServer().getPlayerList().remove(player);
            }
            test.succeed();
        });
    }

    @GameTest
    public void radiationImmunity(GameTestHelper test) {
        var level = test.getLevel();
        var golem = test.spawn(EntityTypes.IRON_GOLEM, POS);
        var cow = test.spawn(EntityTypes.COW, POS);
        var source = MekanismDamageTypes.RADIATION.source(level);
        var checks = new ArrayList<Boolean>();
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, EntityInvulnerabilityCheckEvent.class, event -> {
            if (event.getEntity() == golem) checks.add(event.isInvulnerable());
        });
        var incoming = new ArrayList<LivingEntity>();
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, event -> {
            if (event.getEntity() == golem || event.getEntity() == cow) incoming.add(event.getEntity());
        });
        test.assertTrue(golem.isInvulnerableTo(level, source), "Голем защищён тегом radiation_immune");
        test.assertValueEqual(checks, List.of(true), "Одно событие на прямую проверку");
        test.assertFalse(golem.hurtServer(level, source, 2), "Радиация не проходит");
        test.assertTrue(incoming.isEmpty(), "Проверка иммунитета предшествует входящему урону");
        test.assertTrue(golem.hurtServer(level, level.damageSources().generic(), 2), "Обычный урон проходит");
        test.assertTrue(cow.hurtServer(level, source, 2), "Радиация действует на корову");
        test.assertValueEqual(incoming, List.of(golem, cow), "По одному событию на удар");
        cow.setPermanentlyInvulnerable(true);
        test.assertTrue(cow.isInvulnerableTo(level, source), "Сохранён ванильный иммунитет");
        cow.setPermanentlyInvulnerable(false);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, damage, amount) -> entity != cow);
        test.assertFalse(cow.hurtServer(level, source, 4), "Запрет Fabric");
        test.assertValueEqual(incoming, List.of(golem, cow), "При запрете Fabric обработчики ядра не вызывались");
        test.succeed();
    }

    @GameTest
    public void scuba(GameTestHelper test) {
        var level = test.getLevel();
        var cow = test.spawn(EntityTypes.COW, POS);
        var tank = ContainerType.CHEMICAL.getFilledVariant(MekanismItems.SCUBA_TANK,
                ChemicalUtils.getResource(level.registryAccess(), ChemicalIds.OXYGEN), null);
        tank.set(MekanismDataComponents.SCUBA_TANK_MODE.get(), true);
        cow.setItemSlot(CHEST, tank);
        cow.setItemSlot(HEAD, new ItemStack(MekanismItems.SCUBA_MASK.get()));
        float health = cow.getHealth();
        test.assertFalse(cow.hurtServer(level, level.damageSources().magic(), 3), "Маска и кислород отменяют магию");
        test.assertValueEqual(cow.damageCooldownTime, 0, "Отмена до побочных эффектов");
        tank.set(MekanismDataComponents.SCUBA_TANK_MODE.get(), false);
        test.assertTrue(cow.hurtServer(level, level.damageSources().magic(), 3), "Баллон выключен");
        test.assertValueEqual(cow.getHealth(), health - 3, "Урон с выключенным баллоном");
        test.succeed();
    }

    @GameTest
    public void armor(GameTestHelper test) {
        var level = test.getLevel();
        var cow = test.spawn(EntityTypes.COW, POS);
        var source = level.damageSources().cactus();
        cow.setItemSlot(CHEST, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BODYARMOR, null));
        int before = energy(cow, CHEST);
        float health = cow.getHealth();
        test.assertTrue(cow.hurtServer(level, source, 5), "Частичное поглощение");
        test.assertValueEqual(cow.getHealth(), health - 3, "Кираса поглотила 40%");
        test.assertValueEqual(energy(cow, CHEST), before - 2, "Одно списание");
        test.assertFalse(cow.hurtServer(level, source, 5), "Повтор в течение неуязвимости");
        test.assertValueEqual(energy(cow, CHEST), before - 2, "За отклонённый удар энергия не списана");
        test.assertTrue(cow.hurtServer(level, source, 10), "Более сильный удар в течение неуязвимости");
        test.assertValueEqual(cow.getHealth(), health - 6, "Учтена только разница");
        test.assertValueEqual(energy(cow, CHEST), before - 4, "Оплачена только разница");
        var armored = test.spawn(EntityTypes.COW, POS);
        armored.setItemSlot(CHEST, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BODYARMOR, null));
        armored.getAttribute(Attributes.ARMOR).setBaseValue(15);
        test.assertTrue(armored.hurtServer(level, source, 5), "Урон с ванильной бронёй");
        test.assertValueEqual(armored.getHealth(), health - 1.5F, "Из 5 после брони осталось 2,5, из них кираса поглотила 1");
        test.assertValueEqual(energy(armored, CHEST), before - 1, "Расход после ванильной брони");
        var wearer = test.makeMockPlayer(GameType.SURVIVAL);
        wearer.setItemSlot(CHEST, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BODYARMOR, null));
        float playerHealth = wearer.getHealth();
        test.assertTrue(wearer.hurtServer(level, source, 5), "Путь Player.actuallyHurt");
        test.assertValueEqual(wearer.getHealth(), playerHealth - 3, "Кираса на игроке");
        test.assertValueEqual(energy(wearer, CHEST), before - 2, "Одно списание с игрока");
        var full = test.spawn(EntityTypes.COW, POS);
        full.setItemSlot(CHEST, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BODYARMOR, null));
        full.setItemSlot(HEAD, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_HELMET, null));
        full.setItemSlot(LEGS, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_PANTS, null));
        full.setItemSlot(FEET, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BOOTS, null));
        test.assertFalse(full.hurtServer(level, source, 5), "Полное поглощение");
        test.assertValueEqual(full.getHealth(), health, "Здоровье в полном комплекте");
        test.assertValueEqual(full.hurtTime, 0, "Нет анимации удара");
        test.assertValueEqual(energy(full, CHEST), before - 2, "Защита оплачена");
        test.succeed();
    }

    @GameTest
    public void fall(GameTestHelper test) {
        var cow = test.spawn(EntityTypes.COW, POS);
        var source = test.getLevel().damageSources().fall();
        cow.setItemSlot(FEET, ContainerType.ENERGY.getFilledVariant(MekanismItems.FREE_RUNNERS, null));
        int before = energy(cow, FEET);
        float health = cow.getHealth();
        test.assertFalse(cow.causeFallDamage(9, 0, source), "Нулевой множитель");
        test.assertValueEqual(energy(cow, FEET), before, "Без расхода");
        test.assertFalse(cow.causeFallDamage(9, 1, source), "Отмена падения");
        test.assertValueEqual(energy(cow, FEET), before - 6, "Стоимость поглощения");
        var boots = new ItemStack(MekanismItems.FREE_RUNNERS.get());
        try (var tx = Transaction.openRoot()) {
            var handler = AutomatedEnergyHandler.manual(Capabilities.ENERGY.getCapability(ItemAccess.forStack(boots)));
            test.assertValueEqual(handler.insert(3, tx), 3, "Частичная зарядка");
            tx.commit();
        }
        cow.setItemSlot(FEET, boots);
        test.assertTrue(cow.causeFallDamage(9, 1, source), "Недостаток энергии");
        test.assertValueEqual(cow.getHealth(), health - 3, "Изменённая дистанция");
        test.assertValueEqual(energy(cow, FEET), 0, "Остаток энергии");
        cow.setItemSlot(FEET, ContainerType.ENERGY.getFilledVariant(MekanismItems.FREE_RUNNERS, null));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, LivingFallEvent.class, event -> {
            if (event.getEntity() == cow) event.setCanceled(true);
        });
        test.assertFalse(cow.causeFallDamage(9, 1, source), "Отмена до срабатывания ботинок");
        test.assertValueEqual(energy(cow, FEET), before, "Отменённое событие пропускает обычного слушателя");
        test.succeed();
    }

    @GameTest
    public void jump(GameTestHelper test) {
        var player = player(test);
        player.setItemSlot(FEET, install(test, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKASUIT_BOOTS, null),
                MekanismModules.HYDRAULIC_PROPULSION_UNIT));
        int before = energy(player, FEET);
        player.jumpFromGround();
        double vanilla = player.getDeltaMovement().y;
        test.assertValueEqual(energy(player, FEET), before, "Без BOOST");
        player.setDeltaMovement(Vec3.ZERO);
        var context = new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Лишний ответ"); }
            @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
        };
        new PacketKey(KeySync.BOOST, true).handle(context);
        try {
            player.jumpFromGround();
            test.assertValueEqual(player.getDeltaMovement().y, vanilla, "400 FE недостаточно для усиления");
            test.assertValueEqual(energy(player, FEET), before, "Откат частичного списания");
            var upgraded = install(test, player.getItemBySlot(FEET).copy(), MekanismModules.ENERGY_UNIT, 4);
            player.setItemSlot(FEET, ContainerType.ENERGY.getFilledVariant(ItemAccess.forStack(upgraded), null));
            before = energy(player, FEET);
            test.assertValueEqual(before, 6_400, "Четыре модуля энергии");
            player.setDeltaMovement(Vec3.ZERO);
            player.jumpFromGround();
            test.assertValueEqual(player.getDeltaMovement().y, vanilla + 0.5, "Однократное усиление после прыжка");
            test.assertValueEqual(energy(player, FEET), before - 5_000, "Стоимость прыжка");
            new PacketKey(KeySync.BOOST, false).handle(context);
            test.assertFalse(Mekanism.keyMap.has(player.getUUID(), KeySync.BOOST), "Сервер отпустил BOOST");
            player.setDeltaMovement(Vec3.ZERO);
            player.jumpFromGround();
            test.assertValueEqual(player.getDeltaMovement().y, vanilla, "После отпускания BOOST");
        } finally {
            Mekanism.keyMap.keys.remove(player.getUUID());
        }
        test.succeed();
    }

    @GameTest
    public void mining(GameTestHelper test) {
        var player = player(test);
        var level = test.getLevel();
        var pos = test.absolutePos(POS);
        var state = Blocks.DIRT.defaultBlockState();
        player.setOnGround(true);
        float normal = state.getDestroyProgress(player, level, pos);
        player.setOnGround(false);
        test.assertTrue(state.getDestroyProgress(player, level, pos) < normal, "Штраф в воздухе");
        player.setItemSlot(LEGS, install(test, new ItemStack(MekanismItems.MEKASUIT_PANTS.get()),
                MekanismModules.GYROSCOPIC_STABILIZATION_UNIT));
        var positions = new ArrayList<BlockPos>();
        NeoForge.EVENT_BUS.addListener(BreakSpeed.class, event -> {
            if (event.getEntity() == player) event.getPosition().ifPresent(positions::add);
        });
        test.assertValueEqual(state.getDestroyProgress(player, level, pos), normal, "Гироскоп устранил штраф");
        player.setOnGround(true);
        test.assertValueEqual(state.getDestroyProgress(player, level, pos), normal, "На земле без бонуса");
        test.assertValueEqual(positions, List.of(pos, pos), "Позиция цели и число публикаций");
        NeoForge.EVENT_BUS.addListener(BreakSpeed.class, event -> {
            if (event.getEntity() == player && event.getPosition().isEmpty()) event.setCanceled(true);
        });
        test.assertValueEqual(player.getDestroySpeed(state), 0F, "Отмена прямого запроса без позиции");
        test.assertValueEqual(state.getDestroyProgress(player, level, pos), normal, "Отмена не переходит на следующий запрос");
        test.setBlock(POS, Blocks.DIRT);
        test.setBlock(POS.east(), Blocks.STONE);
        player.setPos(Vec3.atCenterOf(pos.above()));
        player.setXRot(90);
        player.setItemInHand(InteractionHand.MAIN_HAND, install(test, ContainerType.ENERGY.getFilledVariant(MekanismItems.MEKA_TOOL, null),
                MekanismModules.BLASTING_UNIT));
        float area = state.getDestroyProgress(player, level, pos);
        player.setShiftKeyDown(true);
        float single = state.getDestroyProgress(player, level, pos);
        test.assertTrue(single > 0 && Math.abs(area * 3 - single) < 1E-5F,
                "Meka-Tool учитывает соседний камень с твёрдостью 1,5 при добыче земли 0,5");
        test.succeed();
    }

    @GameTest
    public void cardboard(GameTestHelper test) {
        var player = player(test);
        var level = test.getLevel();
        var pos = test.absolutePos(POS);
        test.setBlock(POS, Blocks.STONE);
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var clicks = new ArrayList<BlockPos>();
        NeoForge.EVENT_BUS.addListener(RightClickBlock.class, event -> {
            if (event.getEntity() == player) clicks.add(event.getPos());
        });
        player.setItemInHand(hand, new ItemStack(MekanismBlocks.CARDBOARD_BOX));
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        test.assertTrue(level.getBlockState(pos).is(MekanismBlocks.CARDBOARD_BOX), "Упаковка через FirstUse");
        player.setShiftKeyDown(true);
        var off = InteractionHand.OFF_HAND;
        player.setItemInHand(off, new ItemStack(Items.DIRT));
        var offResult = player.gameMode.useItemOn(player, level, player.getItemInHand(off), off, hit);
        test.assertValueEqual(offResult, InteractionResult.PASS, "Без useWithoutItem во второй руке");
        test.assertTrue(level.isEmptyBlock(pos.above()) && player.getItemInHand(off).count() == 1, "Запрет useItem при PASS блока");
        player.setItemInHand(hand, new ItemStack(Items.DIRT, 2));
        var result = player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        test.assertValueEqual(result, InteractionResult.SUCCESS_SERVER, "Распаковка с занятой рукой");
        test.assertTrue(level.getBlockState(pos).is(Blocks.STONE) && level.isEmptyBlock(pos.above()), "Предмет не применён");
        test.assertValueEqual(player.getItemInHand(hand).count(), 2, "Земля не потрачена");
        test.assertValueEqual(clicks, List.of(pos, pos, pos), "Публикация до FirstUse, без удвоения");
        player.setShiftKeyDown(false);
        player.setItemInHand(hand, new ItemStack(MekanismBlocks.CARDBOARD_BOX));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RightClickBlock.class, event -> {
            if (event.getEntity() == player && event.getHand() == hand) event.setCanceled(true);
        });
        var canceled = player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        test.assertValueEqual(canceled, InteractionResult.FAIL, "Отмена клика до FirstUse");
        test.assertTrue(level.getBlockState(pos).is(Blocks.STONE) && player.getItemInHand(hand).count() == 1, "Упаковки не было");
        test.assertValueEqual(clicks.size(), 3, "Обычный слушатель пропустил отменённое событие");
        player.gameMode.useItemOn(player, level, player.getItemInHand(off), off, hit);
        test.assertTrue(level.getBlockState(pos.above()).is(Blocks.DIRT), "Следующий клик снова применяет предмет");
        test.succeed();
    }
}
