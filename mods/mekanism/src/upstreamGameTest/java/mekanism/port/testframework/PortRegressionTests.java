package mekanism.port.testframework;

import mekanism.common.inventory.container.tile.QIODashboardContainer;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_client.qio.BulkQIOData;
import mekanism.common.network.to_server.PacketGuiInteract;
import mekanism.common.network.to_server.button.PacketTileButtonPress;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.testframework.mixin.TemplateAccess;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class PortRegressionTests {
    @GameTest
    public void templateOrderIgnoresNbt(GameTestHelper test) {
        var id = "mekanismtests:palette_order";
        var structure = StructureTemplateBuilder.withSize(2, 1, 2)
                .set(1, 0, 0, Blocks.STONE.defaultBlockState())
                .set(0, 0, 1, Blocks.BARREL.defaultBlockState(), new CompoundTag()).build();
        var server = test.getLevel().getServer();
        DynamicTest.install(server, id, structure);
        var installed = server.getStructureTemplateManager().get(Identifier.parse(id)).orElseThrow();
        var first = ((TemplateAccess) installed).mekanismtests$palettes().getFirst().blocks().getFirst();
        test.assertValueEqual(new BlockPos(0, 0, 1), first.pos(), "Порядок установки блоков с NBT");
        test.succeed();
    }

    @GameTest
    public void deferredItemIdentity(GameTestHelper test) {
        var formula = new ItemStack(MekanismItems.CRAFTING_FORMULA.value());
        test.assertTrue(formula.is(MekanismItems.CRAFTING_FORMULA), "Потерян DeferredItem");
        var module = new ItemStack(MekanismItems.MODULE, 1, DataComponentPatch.EMPTY);
        var registered = MekanismItems.MODULE.getDelegate();
        test.assertTrue(module.typeHolder() == MekanismItems.MODULE, "Проверка должна использовать стек с DeferredHolder");
        test.assertTrue(module.is(registered) && module.is(MekanismItems.MODULE), "Не распознан модуль с патчем компонентов");
        test.assertFalse(module.is(MekanismItems.CRAFTING_FORMULA.getDelegate()), "Ложное совпадение модуля");
        var bin = new ItemStack(MekanismBlocks.BASIC_BIN.value());
        test.assertTrue(bin.is(MekanismBlocks.BASIC_BIN.getItemHolder()), "Потерян предмет блока");
        test.assertFalse(bin.is(MekanismItems.CRAFTING_FORMULA), "Совпали разные предметы");
        test.assertTrue(bin.is(bin.typeHolder()), "Нарушена идентичность ванильных holder");
        test.succeed();
    }

    @GameTest
    public void dashboardMenuTarget(GameTestHelper test) {
        var local = new BlockPos(1, 1, 1);
        var pos = test.absolutePos(local);
        var block = MekanismBlocks.QIO_DASHBOARD.value();
        test.setBlock(local, block);
        var tile = test.getBlockEntity(local, TileEntityQIODashboard.class);
        var player = test.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(pos.north()));
        tile.getSecurity().setOwnerUUID(player.getUUID());
        var context = new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Лишний ответ"); }
            @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
        };
        var direction = new PacketGuiInteract(PacketGuiInteract.GuiInteraction.TARGET_DIRECTION_BUTTON, pos);
        boolean before = tile.shiftClickIntoFrequency();
        direction.handle(context);
        test.assertTrue(tile.shiftClickIntoFrequency() == before, "Команда без меню");
        var menu = new QIODashboardContainer(1, player.getInventory(), tile, false, BulkQIOData.INITIAL_SERVER);
        player.containerMenu = menu;
        test.setBlock(local.east(), block);
        test.assertTrue(PacketUtils.blockEntity(context, pos.east()) == null, "Доступ к чужой панели");
        direction.handle(context);
        test.assertTrue(tile.shiftClickIntoFrequency() != before, "Не изменилось направление");
        var mode = tile.getSecurity().getMode();
        new PacketGuiInteract(PacketGuiInteract.GuiInteraction.NEXT_SECURITY_MODE, pos).handle(context);
        test.assertTrue(tile.getSecurity().getMode() != mode, "Не изменился режим доступа");
        player.setPos(Vec3.atCenterOf(pos.north(40)));
        test.assertTrue(!menu.stillValid(player) && PacketUtils.blockEntity(context, pos) == null, "Меню осталось доступно издалека");
        player.setPos(Vec3.atCenterOf(pos.north()));
        new PacketTileButtonPress(PacketTileButtonPress.ClickedTileButton.QIO_FREQUENCY_SELECT, pos).handle(context);
        test.assertTrue(player.containerMenu.getType() == MekanismContainerTypes.QIO_FREQUENCY_SELECT_TILE.value(), "Не открыт выбор частоты");
        test.setBlock(local, Blocks.AIR);
        test.setBlock(local, block);
        test.assertTrue(PacketUtils.blockEntity(context, pos) == null, "Старое меню приняло новую панель");
        player.closeContainer();
        test.getLevel().getServer().getPlayerList().remove(player);
        test.succeed();
    }
}
