package com.aetherteam.aetherii.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;

final class TestPlayers {
    private TestPlayers() {}

    static ServerPlayer inMode(GameTestHelper h, GameType mode) {
        // У makeMockServerPlayerInLevel() метод gameMode() всегда возвращает CREATIVE.
        var player = (ServerPlayer) h.makeMockServerPlayer(mode);
        new ServerGamePacketListenerImpl(h.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(mode);
        h.assertTrue(player.gameMode.getGameModeForPlayer() == mode && player.gameMode() == mode, "Режим " + mode);
        return player;
    }
}
