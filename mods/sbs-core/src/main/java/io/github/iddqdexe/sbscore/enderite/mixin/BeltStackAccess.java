package io.github.iddqdexe.sbscore.enderite.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack", remap = false)
public interface BeltStackAccess {
	@Accessor("stack")
	ItemStack sbs$stack();
}
