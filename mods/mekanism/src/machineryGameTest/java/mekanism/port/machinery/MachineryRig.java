package mekanism.port.machinery;

import java.util.List;
import java.util.UUID;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.miner.MinerItemStackFilter;
import mekanism.common.entity.EntityRobit;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.TileEntityTeleporter;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class MachineryRig implements ModInitializer {
    static final String ROOM = "mekanism_gametest:machinery";
    static final BlockPos A = new BlockPos(4, 2, 4);
    static final BlockPos B = A.east(8);

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var nbt = new CompoundTag();
            var size = new ListTag();
            for (int n : new int[]{18, 8, 12}) size.add(IntTag.valueOf(n));
            nbt.put("size", size);
            nbt.put("palette", new ListTag());
            nbt.put("entities", new ListTag());
            nbt.put("blocks", new ListTag());
            server.getStructureTemplateManager().getOrCreate(Identifier.parse(ROOM)).load(BuiltInRegistries.BLOCK, nbt);
        });
    }

    static ServerPlayer player(GameTestHelper test, BlockPos pos) {
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        new ServerGamePacketListenerImpl(test.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
              CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setPos(Vec3.atCenterOf(pos));
        return player;
    }

    static IPayloadContext context(ServerPlayer player) {
        return new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw new AssertionError(payload.type()); }
            @Override public void disconnect(Component reason) { throw new AssertionError(reason.getString()); }
        };
    }

    static long count(List<IInventorySlot> slots, Item item) {
        return slots.stream().map(IInventorySlot::asItemStack).filter(s -> s.is(item)).mapToLong(ItemStack::count).sum();
    }

    static TileEntityDigitalMiner miner(GameTestHelper test, BlockPos pos, UUID owner) {
        var level = test.getLevel();
        level.setBlockAndUpdate(pos, MekanismBlocks.DIGITAL_MINER.get().defaultBlockState());
        var tile = (TileEntityDigitalMiner) level.getBlockEntity(pos);
        var stack = new ItemStack(MekanismBlocks.DIGITAL_MINER);
        tile.applyComponentsFromItemStack(stack);
        tile.getBlockState().getBlock().setPlacedBy(level, pos, tile.getBlockState(), null, stack);
        tile.getSecurity().setOwnerUUID(owner);
        tile.getSecurity().setMode(SecurityMode.PRIVATE);
        tile.setRadiusFromPacket(3);
        tile.setMaxYFromPacket(level.getMaxY());
        tile.setMinYFromPacket(pos.getY() - 1);
        tile.setMaxYFromPacket(pos.getY() - 1);
        var filter = new MinerItemStackFilter();
        filter.setItemType(ItemResource.of(Items.GOLD_BLOCK));
        filter.replaceTarget = Items.DIRT;
        filter.requiresReplacement = true;
        test.assertTrue(tile.getFilterManager().addFilter(filter), "Фильтр Digital Miner");
        return tile;
    }

    static TileEntityTeleporter gate(GameTestHelper test, BlockPos pos, FrequencyIdentity id) {
        return gate(test, test.getLevel(), pos, id);
    }

    static TileEntityTeleporter gate(GameTestHelper test, ServerLevel level, BlockPos pos, FrequencyIdentity id) {
        var frame = MekanismBlocks.TELEPORTER_FRAME.get().defaultBlockState();
        for (int i = 0; i <= 3; i++) {
            level.setBlockAndUpdate(pos.above(i).east(), frame);
            level.setBlockAndUpdate(pos.above(i).west(), frame);
        }
        level.setBlockAndUpdate(pos.above(3), frame);
        level.setBlockAndUpdate(pos, MekanismBlocks.TELEPORTER.get().defaultBlockState());
        var tile = (TileEntityTeleporter) level.getBlockEntity(pos);
        tile.applyComponentsFromItemStack(new ItemStack(MekanismBlocks.TELEPORTER));
        tile.getSecurity().setOwnerUUID(id.ownerUUID());
        tile.setFrequency(FrequencyTypes.TELEPORTER, id, id.ownerUUID());
        test.assertValueEqual(tile.getFrameDirection(), Direction.UP, "Рама телепорта");
        return tile;
    }

    static EntityRobit deploy(GameTestHelper test, ServerPlayer player, BlockPos pad, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pad), Direction.UP, pad, false);
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        test.assertTrue(stack.useOn(use).consumesAction(), "Установка Robit на площадку");
        test.assertTrue(player.getMainHandItem().isEmpty(), "После установки остался предмет Robit");
        var robots = test.getLevel().getEntitiesOfClass(EntityRobit.class, new AABB(pad).inflate(2));
        test.assertValueEqual(robots.size(), 1, "Число Robit на площадке");
        return robots.getFirst();
    }
}
