package mekanism.generators.gametest;

import java.util.UUID;
import mekanism.common.network.PacketUtils;
import mekanism.generators.common.network.to_server.PacketGeneratorsGuiInteract;
import mekanism.generators.common.network.to_server.PacketGeneratorsGuiInteract.GeneratorsGuiInteraction;
import mekanism.generators.common.network.to_server.PacketGeneratorsTileButtonPress;
import mekanism.generators.common.network.to_server.PacketGeneratorsTileButtonPress.ClickedGeneratorsTileButton;
import mekanism.generators.common.registries.GeneratorsContainerTypes;
import mekanism.port.neo.network.handling.IPayloadContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.phys.Vec3;
import java.util.concurrent.atomic.AtomicBoolean;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.lib.radiation.Meltdown.MeltdownExplosion;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import mekanism.generators.common.content.fission.FissionReactorMultiblockData;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.registries.GeneratorsBuilders;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import mekanism.generators.common.tile.fusion.TileEntityFusionReactorController;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.EventHooks;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.Blocks;

public class GeneratorsStructuresTests {
    private static final BlockPos START = new BlockPos(1, 1, 1);

    @GameTest
    public void boundingResistance(GameTestHelper test) {
        var level = test.getLevel();
        var upper = test.absolutePos(START.above());
        test.setBlock(START, Blocks.OBSIDIAN);
        test.setBlock(START.above(), MekanismBlocks.BOUNDING_BLOCK.get());
        var tile = test.getBlockEntity(START.above(), TileEntityBoundingBlock.class);
        var state = level.getBlockState(upper);
        var calculator = new ExplosionDamageCalculator();
        test.assertValueEqual(calculator.getBlockExplosionResistance(null, level, upper, state, state.getFluidState()).orElseThrow(), state.getBlock().getExplosionResistance(), "Сопротивление без привязки");
        tile.setMainLocationOffset(BlockPos.ZERO.below());
        test.assertValueEqual(calculator.getBlockExplosionResistance(null, level, upper, state, state.getFluidState()).orElseThrow(), Blocks.OBSIDIAN.getExplosionResistance(), "Сопротивление основной позиции");
        tile.setMainLocationOffset(null);
        test.succeed();
    }

    @GameTest(maxTicks = 400)
    public void turbine(GameTestHelper test) {
        new GeneratorsBuilders.TurbineBuilder(5, 5) {
            void place() {
                build(test.getLevel(), test.absolutePos(START), false);
            }
        }.place();
        var casing = test.getBlockEntity(START, TileEntityTurbineCasing.class);
        var corner = START.offset(4, 0, 0);
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Турбина не собралась"))
              .thenExecute(() -> {
                  var turbine = casing.getMultiblock();
                  test.assertValueEqual(turbine.blades(), 2, "Лопасти");
                  test.assertTrue(turbine.coils > 0 && turbine.vents > 0, "Нет катушек или вентиляции");
                  try (var tx = Transaction.openRoot()) {
                      var steam = ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ChemicalIds.STEAM));
                      int capacity = Math.toIntExact(turbine.getSteamCapacity());
                      int accepted = turbine.chemicalTank.insert(steam, capacity, tx, AutomationType.EXTERNAL);
                      test.assertValueEqual(accepted, capacity, "Заполнение паром до порога вращения");
                      tx.commit();
                  }
              })
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().energyContainer().getAmountAsLong() > 0, "Пар не дал энергию"))
              .thenExecute(() -> test.setBlock(corner, Blocks.AIR))
              .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Нет угла, турбина работает"))
              .thenExecute(() -> test.setBlock(corner, GeneratorsBlocks.TURBINE_CASING.get()))
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Турбина не собралась повторно"))
              .thenSucceed();
    }

    @GameTest(maxTicks = 400)
    public void fusion(GameTestHelper test) {
        new GeneratorsBuilders.FusionReactorBuilder() {
            void place() {
                build(test.getLevel(), test.absolutePos(START), false);
            }
        }.place();
        var controller = test.getBlockEntity(START.offset(2, 4, 2), TileEntityFusionReactorController.class);
        var wall = START.offset(2, 2, 0);
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(controller.getMultiblock().isFormed(), "Термоядерный реактор не собрался"))
              .thenExecute(() -> {
                  var reactor = controller.getMultiblock();
                  test.assertFalse(reactor.isBurning(), "Самопроизвольное зажигание");
                  test.assertValueEqual(reactor.getVolume(), 125, "Габариты термоядерного реактора");
                  test.setBlock(wall, Blocks.AIR);
              })
              .thenWaitUntil(() -> test.assertFalse(controller.getMultiblock().isFormed(), "Реактор работает без стенки"))
              .thenExecute(() -> test.setBlock(wall, GeneratorsBlocks.LASER_FOCUS_MATRIX.get()))
              .thenWaitUntil(() -> test.assertTrue(controller.getMultiblock().isFormed(), "Не принята лазерная матрица"))
              .thenSucceed();
    }

    private static TileEntityFissionReactorCasing fissionShell(GameTestHelper test) {
        for (var pos : BlockPos.betweenClosed(START, START.offset(2, 3, 2))) {
            if (pos.getX() != 2 || pos.getZ() != 2 || pos.getY() == 1 || pos.getY() == 4) {
                test.setBlock(pos, GeneratorsBlocks.FISSION_REACTOR_CASING.get());
            }
        }
        test.setBlock(START.offset(1, 1, 1), GeneratorsBlocks.FISSION_FUEL_ASSEMBLY.get());
        test.setBlock(START.offset(1, 2, 1), GeneratorsBlocks.CONTROL_ROD_ASSEMBLY.get());
        return test.getBlockEntity(START, TileEntityFissionReactorCasing.class);
    }

    @GameTest(maxTicks = 400)
    public void fission(GameTestHelper test) {
        var casing = fissionShell(test);
        var rod = START.offset(1, 2, 1);
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Реактор деления не собрался"))
              .thenExecute(() -> {
                  var reactor = casing.getMultiblock();
                  test.assertValueEqual(reactor.assemblies.size(), 1, "Число сборок");
                  try (var tx = Transaction.openRoot()) {
                      var fuel = ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ChemicalIds.FISSILE_FUEL));
                      test.assertValueEqual(reactor.fuelTank.insert(fuel, 10, tx, AutomationType.EXTERNAL), 10, "Загрузка топлива");
                      tx.commit();
                  }
                  reactor.setActive(true);
              })
              .thenWaitUntil(() -> test.assertTrue(!casing.getMultiblock().wasteTank.isEmpty(), "Нет ядерных отходов"))
              .thenExecute(() -> {
                  var reactor = casing.getMultiblock();
                  var config = MekanismGeneratorsConfig.generators;
                  boolean enabled = config.fissionMeltdownsEnabled.get();
                  double chance = config.fissionMeltdownChance.get();
                  try {
                      config.fissionMeltdownsEnabled.set(false);
                      config.fissionMeltdownChance.set(1);
                      overheat(reactor);
                      reactor.tick(test.getLevel());
                      test.assertTrue(reactor.isForceDisabled() && !reactor.isActive(), "Не сработала аварийная остановка");
                      reactor.setActive(true);
                      test.assertFalse(reactor.isActive(), "Удалось обойти блокировку пуска");
                      reactor.heatCapacitor.setHeat(300 * reactor.heatCapacitor.getHeatCapacity(), null);
                      reactor.reactorDamage = 0;
                      reactor.tick(test.getLevel());
                      test.assertFalse(reactor.isForceDisabled(), "Не снята блокировка после охлаждения и ремонта");
                  } finally {
                      config.fissionMeltdownsEnabled.set(enabled);
                      config.fissionMeltdownChance.set(chance);
                  }
                  test.setBlock(rod, Blocks.AIR);
              })
              .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Сборка без управляющего стержня"))
              .thenExecute(() -> test.setBlock(rod, GeneratorsBlocks.CONTROL_ROD_ASSEMBLY.get()))
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Реактор не собрался повторно"))
              .thenSucceed();
    }

    @GameTest(maxTicks = 400)
    public void glassAccess(GameTestHelper test) {
        var casing = fissionShell(test);
        var west = START.above().south();
        var east = west.east(2);
        test.setBlock(west, GeneratorsBlocks.REACTOR_GLASS.get());
        test.setBlock(east, GeneratorsBlocks.REACTOR_GLASS.get());
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Реактор со стеклом"))
              .thenExecute(() -> {
                  var player = test.makeMockServerPlayerInLevel();
                  var context = new IPayloadContext() {
                      @Override public ServerPlayer player() { return player; }
                      @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Лишний ответ"); }
                      @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
                  };
                  var controller = (TileEntityFissionReactorCasing) casing.getStructure().getController();
                  var pos = controller.getBlockPos();
                  boolean fromWest = pos.getX() > test.absolutePos(west).getX();
                  var local = fromWest ? west : east;
                  var point = Vec3.atCenterOf(test.absolutePos(local));
                  int sign = fromWest ? -1 : 1;
                  player.setPos(point.add(sign, 0, 0));
                  test.useBlock(local, player);
                  var reactor = casing.getMultiblock();
                  reactor.setActive(true);
                  test.assertTrue(reactor.isActive(), "Не запущен реактор");
                  var scram = new PacketGeneratorsGuiInteract(GeneratorsGuiInteraction.FISSION_ACTIVE, pos, 0);
                  var allowed = point.add(sign * (player.blockInteractionRange() + 4.2), -1, 0);
                  player.setPos(allowed);
                  test.assertFalse(Container.stillValidBlockEntity(controller, player), "Контроллер слишком близко");
                  test.assertTrue(PacketUtils.blockEntity(context, pos) == controller, "Стекло недоступно");
                  new PacketGeneratorsTileButtonPress(ClickedGeneratorsTileButton.TAB_STATS, pos).handle(context);
                  test.assertTrue(player.containerMenu.getType() == GeneratorsContainerTypes.FISSION_REACTOR_STATS.value(), "Нет статистики");
                  new PacketGeneratorsTileButtonPress(ClickedGeneratorsTileButton.TAB_MAIN, pos).handle(context);
                  test.assertTrue(player.containerMenu.getType() == GeneratorsContainerTypes.FISSION_REACTOR.value(), "Нет основной вкладки");
                  scram.handle(context);
                  test.assertFalse(reactor.isActive(), "Не сработал SCRAM через стекло");
                  reactor.setActive(true);
                  player.setPos(point.add(sign * 20, 0, 0));
                  scram.handle(context);
                  test.assertTrue(reactor.isActive() && !player.containerMenu.stillValid(player), "Принята команда издалека");
                  player.setPos(allowed);
                  test.assertTrue(player.containerMenu.stillValid(player), "Не восстановлена досягаемость");
                  test.setBlock(local, Blocks.AIR);
                  test.setBlock(local, GeneratorsBlocks.REACTOR_GLASS.get());
                  scram.handle(context);
                  test.assertTrue(reactor.isActive() && PacketUtils.blockEntity(context, pos) == null, "Принята команда после замены стекла");
                  player.closeContainer();
              }).thenSucceed();
    }

    private static void overheat(FissionReactorMultiblockData reactor) {
        reactor.reactorDamage = FissionReactorMultiblockData.MAX_DAMAGE;
        reactor.heatCapacitor.setHeat(2_000 * reactor.heatCapacitor.getHeatCapacity(), null);
    }

    @GameTest(maxTicks = 400)
    public void protectedSurroundings(GameTestHelper test) {
        var casing = fissionShell(test);
        var seen = new AtomicBoolean();
        var marker = START.east(3);
        test.setBlock(marker, Blocks.GLASS);
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Реактор деления не собрался"))
              .thenExecute(() -> {
                  var reactor = casing.getMultiblock();
                  UUID id = reactor.inventoryID;
                  NeoForge.EVENT_BUS.addListener(EventHooks.ExplosionStart.class, event -> {
                      if (event.explosion instanceof MeltdownExplosion explosion && id.equals(explosion.getMultiblockID())) {
                          event.setCanceled(true);
                          seen.set(true);
                      }
                  });
                  var config = MekanismGeneratorsConfig.generators;
                  double chance = config.fissionMeltdownChance.get();
                  try {
                      config.fissionMeltdownChance.set(1);
                      overheat(reactor);
                      reactor.tick(test.getLevel());
                      reactor.heatCapacitor.setHeat(300 * reactor.heatCapacitor.getHeatCapacity(), null);
                      reactor.reactorDamage = 0;
                  } finally {
                      config.fissionMeltdownChance.set(chance);
                  }
              })
              .thenWaitUntil(() -> test.assertTrue(seen.get(), "Авария не вызвала событие взрыва"))
              .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Отмена должна ограничить взрыв корпусом"))
              .thenExecuteAfter(105, () -> test.assertBlockPresent(Blocks.GLASS, marker))
              .thenSucceed();
    }
}
