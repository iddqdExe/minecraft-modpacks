package mekanism.port.tests;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import java.util.function.Function;
import mekanism.api.security.SecurityMode;
import mekanism.client.gui.GuiMekanism;
import mekanism.common.Mekanism;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.lib.multiblock.IMultiblock;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityChemicalTank.GasMode;
import mekanism.common.tile.TileEntitySecurityDesk;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.interfaces.IFluidContainerManager;
import mekanism.common.tile.interfaces.IFluidContainerManager.ContainerEditMode;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.tile.laser.TileEntityLaserAmplifier;
import mekanism.common.tile.laser.TileEntityLaserAmplifier.RedstoneOutput;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityResistiveHeater;
import mekanism.common.tile.machine.TileEntityRotaryCondensentrator;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import mekanism.common.tile.qio.TileEntityQIORedstoneAdapter;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

record MachineMenuChecks(ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection,
                         BlockPos spawn, Map<String, BlockPos> targets) implements AutoCloseable {
    static MachineMenuChecks prepare(ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection) {
        BlockPos spawn = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
        var targets = server.computeOnServer(s -> MachineFixtures.place(connection.getServerPlayer(), connection.getServerLevel(), spawn.offset(10, 0, 0)));
        return new MachineMenuChecks(context, server, connection, spawn, targets);
    }

    @Override
    public void close() {
        // FCAP выгружает SERVER при отключении клиента в той же JVM. Останавливаем тики
        // тестовых машин до отключения, иначе вторичная ошибка скрывает причину сбоя.
        server.runOnServer(s -> {
            if (!s.getPlayerList().getPlayers().isEmpty()) {
                var player = connection.getServerPlayer();
                if (player.containerMenu != player.inventoryMenu) player.closeContainer();
            }
            for (var pos : targets.values()) s.overworld().removeBlock(pos, false);
        });
    }

    void check(boolean reopened) {
        context.runOnClient(client -> client.gui.toastManager().clear());
        targets.forEach((block, pos) -> {
            String type = switch (block) {
                case "basic_energy_cube", "basic_fluid_tank", "basic_chemical_tank" -> block.substring(6);
                case "personal_chest", "personal_barrel" -> "personal_storage_block";
                case "boiler_casing" -> "thermoelectric_boiler";
                case "induction_casing" -> "induction_matrix";
                default -> block.endsWith("_factory") ? "factory" : block;
            };
            System.out.println("MekUI open " + block + " " + pos);
            visit(pos);
            context.waitFor(c -> c.level.getBlockEntity(pos) instanceof TileEntityMekanism tile
                    && tile.getBlockState().is(BuiltInRegistries.BLOCK.getOptional(Mekanism.rl(block)).orElseThrow())
                    && formed(tile), 200);
            server.runOnServer(s -> {
                var player = connection.getServerPlayer();
                var level = connection.getServerLevel();
                var machine = (TileEntityMekanism) level.getBlockEntity(pos);
                if (!reopened) MachineFixtures.contents(machine, true);
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
                if (!formed(machine) || !player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit).consumesAction()) {
                    throw new AssertionError("Не открылась машина " + block);
                }
            });
            verify(block, type, pos, reopened);
            String tab = switch (block) {
                case "digital_miner" -> "digital_miner_config";
                case "boiler_casing" -> "boiler_stats";
                case "induction_casing" -> "matrix_stats";
                case "qio_drive_array" -> "qio_frequency_select_tile";
                default -> null;
            };
            if (tab != null) {
                if (block.equals("digital_miner")) click(110, 61);
                else click(-13, 15);
                verify(tab, tab, pos, reopened);
                if (tab.endsWith("_stats")) click(-13, 15);
                else click(10, 10);
                checkMenu(pos, type);
            }
            context.runOnClient(client -> client.player.closeContainer());
            context.waitFor(c -> c.gui.screen() == null && c.player.containerMenu == c.player.inventoryMenu, 100);
            connection.waitForServerboundPackets();
            server.runOnServer(s -> {
                var player = connection.getServerPlayer();
                if (player.containerMenu != player.inventoryMenu) throw new AssertionError("Не закрыто " + block);
            });
        });
        visit(spawn.south(2));
    }

    private void visit(BlockPos pos) {
        server.runOnServer(s -> connection.getServerPlayer().connection.teleport(pos.getX() + 0.5, spawn.getY(), pos.getZ() - 1.5, 0, 15));
        connection.waitForClientboundPackets();
    }

    private static boolean formed(TileEntityMekanism tile) {
        return !(tile instanceof IMultiblock<?> multi) || multi.getMultiblock().isFormed();
    }

    private void verify(String block, String type, BlockPos pos, boolean reopened) {
        checkMenu(pos, type);
        var button = server.computeOnServer(s -> {
            var tile = tile(connection.getServerLevel(), pos);
            MachineFixtures.contents(tile, false);
            MachineFixtures.stats(tile, type);
            return Button.forMachine(type, tile);
        });
        if (button != null) {
            Object expected = reopened ? button.after : button.before;
            checkState(pos, button, expected);
            if (!reopened) {
                if (type.equals("resistive_heater")) {
                    click(67, 57);
                    context.runOnClient(c -> {
                        for (char digit : button.after.toString().toCharArray()) {
                            if (!c.gui.screen().charTyped(new CharacterEvent(digit))) throw new AssertionError("Не введена цифра " + digit);
                        }
                    });
                }
                click(button.x, button.y);
                checkState(pos, button, button.after);
            }
        }
        String screen = context.computeOnClient(c -> {
            var gui = (GuiMekanism<?>) c.gui.screen();
            if (gui.getMenu() != menu(c.player, pos, type) || gui.children().isEmpty()) throw new AssertionError("Пустой экран " + type);
            if (gui.getLeftPos() < 0 || gui.getTopPos() < 0) throw new AssertionError("Обрезан экран " + type);
            var models = c.getModelManager().getBlockStateModelSet();
            if (models.get(c.level.getBlockState(pos)) == models.missingModel()) throw new AssertionError("Нет модели " + block);
            MachineFixtures.contents(tile(c.level, pos), false);
            MachineFixtures.stats(tile(c.level, pos), type);
            return gui.getClass().getSimpleName();
        });
        String phase = reopened ? "after" : "before";
        context.takeScreenshot(phase + "_" + block);
        System.out.println("MekUI OK " + phase + " " + block + " " + type + " " + screen + " " + (button == null ? "-" : button.after));
    }

    private static TileEntityMekanism tile(Level level, BlockPos pos) {
        return (TileEntityMekanism) level.getBlockEntity(pos);
    }

    private void checkMenu(BlockPos pos, String type) {
        int id = server.computeOnServer(s -> {
            var player = connection.getServerPlayer();
            var menu = menu(player, pos, type);
            if (!menu.stillValid(player) || !menu.canPlayerAccess(player)) throw new AssertionError("Нет доступа к " + type);
            return menu.containerId;
        });
        context.waitFor(c -> c.gui.screen() instanceof GuiMekanism<?> gui && gui.getMenu().containerId == id, 100);
        context.waitTicks(3);
        context.runOnClient(c -> {
            if (!(c.gui.screen() instanceof GuiMekanism<?> gui) || gui.getMenu() != menu(c.player, pos, type)
                    || gui.getMenu().containerId != id) throw new AssertionError("Нет экрана " + type);
        });
    }

    private static MekanismContainer menu(Player player, BlockPos pos, String type) {
        if (!(player.containerMenu instanceof MekanismContainer menu) || menu.getTileEntity() == null
                || menu.getTileEntity() != player.level().getBlockEntity(pos)
                || !Mekanism.rl(type).equals(BuiltInRegistries.MENU.getKey(menu.getType()))) {
            throw new AssertionError("Ожидалось меню " + type + " в " + pos + ", получено " + player.containerMenu);
        }
        return menu;
    }

    private void click(int x, int y) {
        context.runOnClient(c -> {
            var gui = (GuiMekanism<?>) c.gui.screen();
            int left = gui.getLeftPos() + (x == Button.RIGHT ? gui.getImageWidth() + 12 : x);
            var event = new MouseButtonEvent(left, gui.getTopPos() + y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
            if (!gui.mouseClicked(event, false)) throw new AssertionError("Кнопка не нажата " + gui);
            gui.mouseReleased(event);
        });
        connection.waitForServerboundPackets();
    }

    private void checkState(BlockPos pos, Button button, Object expected) {
        Object actual = server.computeOnServer(s -> button.state.apply(tile(connection.getServerLevel(), pos)));
        if (!expected.equals(actual)) throw new AssertionError("Сервер " + pos + " — ожидалось " + expected + ", получено " + actual);
        context.waitFor(c -> expected.equals(button.state.apply(tile(c.level, pos))), 100);
    }

    private record Button(int x, int y, Object before, Object after, Function<TileEntityMekanism, Object> state) {
        static final int RIGHT = Integer.MAX_VALUE;

        static Button forMachine(String type, TileEntityMekanism tile) {
            return switch (type) {
                case "digital_miner_config", "qio_frequency_select_tile", "matrix_stats", "boiler_stats" -> null;
                case "factory" -> new Button(-13, 75, false, true, t -> ((TileEntityFactory<?>) t).isSorting());
                case "security_desk" -> new Button(73, 121, SecurityMode.PUBLIC, SecurityMode.PRIVATE,
                        t -> ((TileEntitySecurityDesk) t).getFreq().getSecurity());
                case "qio_dashboard" -> new Button(-13, 72, true, false, t -> ((TileEntityQIODashboard) t).shiftClickIntoFrequency());
                case "qio_redstone_adapter" -> new Button(16, 71, false, true, t -> ((TileEntityQIORedstoneAdapter) t).isInverted());
                case "laser_amplifier" -> new Button(RIGHT, 120, RedstoneOutput.OFF, RedstoneOutput.ENTITY_DETECTION,
                        t -> ((TileEntityLaserAmplifier) t).getOutputMode());
                case "rotary_condensentrator" -> new Button(13, 13, false, true, t -> ((TileEntityRotaryCondensentrator) t).getMode());
                case "resistive_heater" -> new Button(120, 57, TileEntityResistiveHeater.BASE_USAGE, 731,
                        t -> ((TileEntityResistiveHeater) t).energyContainer().getEnergyPerTick());
                case "electrolytic_separator" -> new Button(12, 77, GasMode.IDLE, GasMode.DUMPING_EXCESS, t -> ((TileEntityElectrolyticSeparator) t).dumpLeft);
                case "chemical_tank" -> new Button(164, 77, GasMode.IDLE, GasMode.DUMPING_EXCESS, t -> ((TileEntityChemicalTank) t).dumping);
                case "fluid_tank", "dynamic_tank" -> new Button(RIGHT, 147, ContainerEditMode.BOTH, ContainerEditMode.FILL,
                        t -> ((IFluidContainerManager) t).getContainerEditMode());
                default -> tile.supportsRedstone() ? new Button(RIGHT, 146, RedstoneControl.DISABLED, RedstoneControl.HIGH,
                        TileEntityMekanism::getControlType) : null;
            };
        }
    }
}
