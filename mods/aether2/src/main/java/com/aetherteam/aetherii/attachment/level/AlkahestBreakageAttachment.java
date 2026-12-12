package com.aetherteam.aetherii.attachment.level;

import com.aetherteam.aetherii.network.packet.clientbound.AlkahestFizzPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.aetherteam.aetherii.block.fluid.AlkahestFluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import java.util.HashMap;
import java.util.ArrayList;

public class AlkahestBreakageAttachment {
    private final HashMap<BlockPos, BreakageData> blockBreakage = new HashMap<>();

    public void postTickUpdate(ServerLevel level) {
        if (this.blockBreakage.isEmpty()) return;
        int now = level.getServer().getTickCount();
        // Разрушение вызывает обновления соседей. Обрабатываем снимок, чтобы новые записи дождались следующего тика.
        for (BlockPos key : new ArrayList<>(this.blockBreakage.keySet())) {
            BreakageData value = this.blockBreakage.get(key);
            StaticData data = value.staticData();
            if (!level.hasChunkAt(data.sourcePos()) || !level.hasChunkAt(key)) {
                this.blockBreakage.remove(key);
                continue;
            }
            var source = level.getFluidState(data.sourcePos());
            if (!source.isSource() || !(source.getType() instanceof AlkahestFluid)
                    || !AlkahestFluid.canDamageBlock(level.getBlockState(key), source)) {
                this.blockBreakage.remove(key);
                sendProgress(level, key, -1);
                continue;
            }
            if (now % data.timeDelay() != 0 || now - data.initialTime() < data.timeDelay()) continue;
            int progress = value.destroyProgress() + data.destroySpeed();
            if (progress >= 9) {
                this.blockBreakage.remove(key);
                if (!data.drop()) level.setBlock(data.sourcePos(), Blocks.AIR.defaultBlockState(), 3);
                level.destroyBlock(key, data.drop());
                sendProgress(level, key, -1);
                var fizz = new AlkahestFizzPacket(key, Direction.DOWN, new Vec3(0, 0.5, 0));
                for (ServerPlayer player : level.players()) ServerPlayNetworking.send(player, fizz);
            } else {
                this.blockBreakage.put(key, new BreakageData(progress, data));
                sendProgress(level, key, progress);
            }
        }
    }

    private static void sendProgress(ServerLevel level, BlockPos key, int progress) {
        var packet = new ClientboundBlockDestructionPacket(key.hashCode(), key, progress);
        for (ServerPlayer player : level.players()) player.connection.send(packet);
    }

    public HashMap<BlockPos, BreakageData> getBlockBreakage() {
        return this.blockBreakage;
    }

    public record BreakageData(int destroyProgress, StaticData staticData) {

    }

    public record StaticData(BlockPos sourcePos, int destroySpeed, boolean drop, int initialTime, int timeDelay) {

    }
}
