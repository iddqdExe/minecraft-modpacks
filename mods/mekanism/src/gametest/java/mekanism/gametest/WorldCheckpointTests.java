package mekanism.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static mekanism.gametest.InfuserFixture.*;

/** Вторая JVM читает блок прямо из чанка первого запуска. Вне мира сохраняются только адрес и ревизия. */
public class WorldCheckpointTests {
    @GameTest(maxTicks = 400)
    public void persistentWorld(GameTestHelper test) throws IOException {
        test.assertTrue(Path.of("").toAbsolutePath().normalize().endsWith(Path.of("build", "gametest", "server")),
                "Для checkpoint нужен изолированный каталог сервера");
        var address = Path.of("checkpoints", "world-position.txt");
        var revision = System.getProperty("mekanism.test.head");
        var level = test.getLevel();
        if ("save".equals(System.getProperty("mekanism.test.checkpoint"))) {
            Files.createDirectories(address.getParent());
            Files.deleteIfExists(address);
            var machine = place(test);
            insert(test, Direction.DOWN, Items.REDSTONE, 2);
            insert(test, Direction.UP, item("ingot_osmium"), 1);
            charge(test, CAPACITY);
            setSide(machine, TransmissionType.ENERGY, RelativeSide.FRONT, DataType.NONE);
            test.startSequence().thenWaitUntil(() -> test.assertValueEqual(100, progress(machine), "Половина операции"))
                    .thenExecute(() -> {
                        setControl(machine, RedstoneControl.HIGH);
                        machine.setChanged();
                        level.getServer().saveEverything(true, true, true);
                        try {
                            Files.write(address, List.of(revision, Long.toString(machine.getBlockPos().asLong())));
                        } catch (IOException e) {
                            throw test.assertionException(e.toString());
                        }
                    }).thenSucceed();
            return;
        }
        var lines = Files.readAllLines(address);
        test.assertValueEqual(revision, lines.getFirst(), "Ревизия при сохранении мира");
        var pos = BlockPos.of(Long.parseLong(lines.getLast()));
        int x = pos.getX() >> 4;
        int z = pos.getZ() >> 4;
        level.setChunkForced(x, z, true);
        var tile = level.getBlockEntity(pos);
        test.assertTrue(tile instanceof TileEntityMetallurgicInfuser, "Нет машины в сохранённом чанке " + pos);
        var machine = (TileEntityMetallurgicInfuser) tile;
        test.assertValueEqual(100, progress(machine), "Потерян прогресс в мире");
        test.assertValueEqual(500L, energy(machine), "Изменилась энергия в мире");
        test.assertValueEqual(20, chemicalAmount(machine), "Потерян химикат");
        test.assertValueEqual(RedstoneControl.HIGH, control(machine), "Сброшено управление");
        test.assertValueEqual(DataType.NONE, side(machine, TransmissionType.ENERGY, RelativeSide.FRONT), "Сброшена сторона");
        test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_osmium")), getItem(machine, INPUT)), "Нет осмия");
        setControl(machine, RedstoneControl.DISABLED);
        test.startSequence().thenWaitUntil(() -> test.assertTrue(
                        ItemStack.matches(new ItemStack(item("basic_control_circuit")), getItem(machine, OUTPUT)), "Одна схема"))
                .thenExecute(() -> {
                    test.assertTrue(energy(machine) == 0 && chemicalAmount(machine) == 0 && getItem(machine, INPUT).isEmpty(),
                            "Повторное открытие мира изменило расход ресурсов");
                    level.setChunkForced(x, z, false);
                }).thenSucceed();
    }
}
