package io.github.iddqdexe.sbscore.eyes.mixin;

import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "com.teamremastered.endrem.block.AncientPortalFrame", remap = false)
public interface PortalShape {
	@Invoker("getCompletedPortalShape")
	static BlockPattern sbs$pattern(boolean filled) {
		throw new AssertionError();
	}
}
