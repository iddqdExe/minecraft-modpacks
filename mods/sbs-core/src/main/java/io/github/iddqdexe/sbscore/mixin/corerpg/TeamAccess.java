package io.github.iddqdexe.sbscore.mixin.corerpg;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.UUID;

@Pseudo
@Mixin(targets = "dev.nightbeam.corerpg.quests.team.Team", remap = false)
public interface TeamAccess {
	@Invoker("freeToJoin") boolean sbsCore$isOpen();
	@Invoker("isMember") boolean sbsCore$isMember(UUID player);
}
