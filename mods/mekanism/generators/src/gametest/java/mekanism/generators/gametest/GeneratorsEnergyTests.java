package mekanism.generators.gametest;

import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.tile.TileEntityAdvancedSolarGenerator;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.tile.TileEntityGasGenerator;
import mekanism.generators.common.tile.TileEntityGenerator;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import mekanism.generators.common.tile.TileEntityWindGenerator;
import mekanism.port.neo.transfer.fluid.FluidResource;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

public class GeneratorsEnergyTests {
    private static final BlockPos SOURCE = new BlockPos(3, 2, 3);

    @GameTest(maxTicks = 150)
    public void solar(GameTestHelper test) {
        sun(test, GeneratorsBlocks.SOLAR_GENERATOR.get(), TileEntitySolarGenerator.class);
    }

    @GameTest(maxTicks = 150)
    public void advancedSolar(GameTestHelper test) {
        sun(test, GeneratorsBlocks.ADVANCED_SOLAR_GENERATOR.get(), TileEntityAdvancedSolarGenerator.class);
    }

    private static void sun(GameTestHelper test, Block block, Class<? extends TileEntitySolarGenerator> type) {
        test.setTime(6000);
        var line = place(test, block, type);
        var panel = line.source();
        test.startSequence().thenWaitUntil(line::assertPowered)
              .thenExecute(() -> {
                  test.assertTrue(panel.canSeeSun() && panel.getProductionRate() > 0, "Нет выработки днём");
                  for (int x = -1; x <= 1; x++) {
                      for (int z = -1; z <= 1; z++) test.setBlock(SOURCE.offset(x, 4, z), Blocks.STONE);
                  }
              }).thenWaitUntil(() -> test.assertTrue(!panel.canSeeSun() && panel.getProductionRate() == 0,
                    "Под крышей панель должна остановиться")).thenSucceed();
    }

    @GameTest(maxTicks = 150)
    public void wind(GameTestHelper test) {
        var line = place(test, GeneratorsBlocks.WIND_GENERATOR.get(), TileEntityWindGenerator.class);
        test.startSequence().thenWaitUntil(line::assertPowered)
              .thenExecute(() -> {
                  test.assertTrue(line.source().getCurrentGeneration() > 0, "Нет выработки на ветру");
                  test.setBlock(SOURCE.above(5), Blocks.STONE);
              }).thenWaitUntil(() -> test.assertValueEqual(0, line.source().getCurrentGeneration(),
                    "Под крышей ветряк должен остановиться")).thenSucceed();
    }

    @GameTest(maxTicks = 350)
    public void bioFuelToAlloy(GameTestHelper test) {
        var line = place(test, GeneratorsBlocks.BIO_GENERATOR.get(), TileEntityBioGenerator.class);
        line.source().getInventorySlots().getFirst().setContents(ItemResource.of(new ItemStack(MekanismItems.BIO_FUEL.get())), 1, null);
        var slots = line.machine().getInventorySlots();
        slots.get(0).setContents(ItemResource.of(new ItemStack(Items.REDSTONE)), 1, null);
        slots.get(1).setContents(ItemResource.of(new ItemStack(Items.COPPER_INGOT)), 1, null);
        test.startSequence().thenWaitUntil(line::assertPowered)
              .thenWaitUntil(() -> test.assertTrue(!slots.get(2).asItemStack().isEmpty(), "Нет сплава"))
              .thenExecute(() -> {
                  var output = slots.get(2).asItemStack();
                  test.assertTrue(output.is(MekanismItems.INFUSED_ALLOY) && output.getCount() == 1, "Неверный сплав");
                  test.assertTrue(line.source().bioFuelTank.isEmpty(), "Осталось биотопливо");
                  test.assertValueEqual(600L, line.stored(), "64 × 25 FE за вычетом 200 × 5 FE на сплав");
              }).thenSucceed();
    }

    @GameTest(maxTicks = 200)
    public void gas(GameTestHelper test) {
        var line = place(test, GeneratorsBlocks.GAS_BURNING_GENERATOR.get(), TileEntityGasGenerator.class);
        var fuel = ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ChemicalIds.ETHENE));
        var tank = line.source().getFuelTank();
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(100, tank.insert(fuel, 100, tx, AutomationType.EXTERNAL), "Заправка этиленом");
            tx.commit();
        }
        test.startSequence().thenWaitUntil(line::assertPowered)
              .thenWaitUntil(() -> test.assertTrue(tank.isEmpty(), "Остался этилен"))
              .thenExecute(() -> test.assertValueEqual(800L, line.stored(), "100 единиц этилена по 8 FE"))
              .thenSucceed();
    }

    @GameTest(maxTicks = 250)
    public void heat(GameTestHelper test) {
        var line = place(test, GeneratorsBlocks.HEAT_GENERATOR.get(), TileEntityHeatGenerator.class);
        var lava = line.source().lavaTank;
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(1000, lava.insert(FluidResource.of(Fluids.LAVA), 1000, tx, AutomationType.EXTERNAL), "Заправка лавой");
            tx.commit();
        }
        test.startSequence().thenWaitUntil(line::assertPowered)
              .thenWaitUntil(() -> test.assertTrue(lava.isEmpty(), "Ведро лавы должно израсходоваться"))
              .thenSucceed();
    }

    private static <T extends TileEntityGenerator> Line<T> place(GameTestHelper test, Block block, Class<T> type) {
        test.setBlock(SOURCE, block);
        var source = test.getBlockEntity(SOURCE, type);
        var stack = new ItemStack(block);
        source.applyComponentsFromItemStack(stack);
        block.setPlacedBy(test.getLevel(), test.absolutePos(SOURCE), source.getBlockState(), null, stack);
        var cable = source instanceof TileEntitySolarGenerator ? SOURCE.below() : SOURCE.relative(source.getDirection());
        var end = cable.east();
        test.setBlock(end, MekanismBlocks.METALLURGIC_INFUSER.get());
        var machine = test.getBlockEntity(end, TileEntityMetallurgicInfuser.class);
        machine.applyComponentsFromItemStack(new ItemStack(MekanismBlocks.METALLURGIC_INFUSER));
        test.setBlock(cable, MekanismBlocks.BASIC_UNIVERSAL_CABLE.get());
        test.assertValueEqual(0L, machine.getEnergyContainer().getAmountAsLong(), "Начальный заряд");
        return new Line<>(test, source, test.getBlockEntity(cable, TileEntityUniversalCable.class), machine);
    }

    private record Line<T extends TileEntityGenerator>(GameTestHelper test, T source, TileEntityUniversalCable cable,
                                                       TileEntityMetallurgicInfuser machine) {
        void assertPowered() {
            test.assertTrue(cable.getTransmitter().hasTransmitterNetwork(), "Нет сети кабеля");
            test.assertTrue(machine.getEnergyContainer().getAmountAsLong() > 0, "Наполнитель не получил FE");
        }

        long stored() {
            return source.energyContainer().getAmountAsLong() + cable.getTransmitter().getBufferWithFallback()
                  + machine.getEnergyContainer().getAmountAsLong();
        }
    }
}
