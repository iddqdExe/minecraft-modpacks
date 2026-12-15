package io.github.iddqdexe.sbscore.mixin.corerpg;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.commands.TeamCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Brigadier сохраняет требование первого корня. До слияния переносим его на все ванильные ветки. */
@Mixin(TeamCommand.class)
abstract class VanillaTeamCommandMixin {
	@ModifyArg(method = "register", at = @At(value = "INVOKE", target =
			"Lcom/mojang/brigadier/CommandDispatcher;register(Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;)Lcom/mojang/brigadier/tree/LiteralCommandNode;"),
			index = 0, allow = 1)
	private static LiteralArgumentBuilder<CommandSourceStack> sbsCore$protectVanillaBranches(
			LiteralArgumentBuilder<CommandSourceStack> vanilla) {
		var root = Commands.literal(vanilla.getLiteral());
		for (var child : vanilla.getArguments()) {
			var protectedChild = child.createBuilder().requires(vanilla.getRequirement().and(child.getRequirement()));
			child.getChildren().forEach(protectedChild::then);
			root.then(protectedChild);
		}
		return root;
	}
}
