package io.github.iddqdexe.sbscore.party.mixin;

import dev.nightbeam.corerpg.quests.network.Payloads;
import dev.nightbeam.corerpg.quests.server.ServerQuests;
import io.github.iddqdexe.sbscore.party.PartyTest;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerQuests.class, remap = false)
abstract class CaptureStateMixin {
	// У EmbeddedChannel нет клиентского рукопожатия Fabric. Пакет к этому моменту уже сжат.
	@Inject(method = "send", at = @At("HEAD"))
	private void capture(ServerPlayer player, CustomPacketPayload payload, CallbackInfo ci) {
		if (payload instanceof Payloads.SyncState state) PartyTest.capture(player, state);
	}
}
