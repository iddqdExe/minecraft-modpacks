package io.github.iddqdexe.sbscore.mixin.corerpg;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Pseudo
@Mixin(targets = "dev.nightbeam.corerpg.quests.server.ServerQuests", remap = false)
abstract class ServerQuestsMixin {
	@Shadow @Final private MinecraftServer server;
	@Shadow public abstract void sendState(ServerPlayer player);

	@Unique private boolean sbsCore$partiesChanged;
	@Unique private final Set<UUID> sbsCore$updated = new HashSet<>();

	@Inject(method = {"onTeamUpdated", "onTeamDeleted"}, at = @At("HEAD"), require = 2)
	private void sbsCore$markPartiesChanged(CallbackInfo ci) {
		sbsCore$partiesChanged = true;
		sbsCore$updated.clear();
	}

	@Inject(method = "sendState", at = @At("RETURN"))
	private void sbsCore$rememberRecipient(ServerPlayer player, CallbackInfo ci) {
		if (sbsCore$partiesChanged) sbsCore$updated.add(player.getUUID());
	}

	// После штатной очереди участников дополняем рассылку. Каждый получает свой SyncState.
	@Inject(method = "tick", at = @At("TAIL"))
	private void sbsCore$refreshParties(CallbackInfo ci) {
		if (!sbsCore$partiesChanged) return;
		sbsCore$partiesChanged = false;
		for (var player : server.getPlayerList().getPlayers()) {
			if (!sbsCore$updated.contains(player.getUUID())) sendState(player);
		}
		sbsCore$updated.clear();
	}
}
