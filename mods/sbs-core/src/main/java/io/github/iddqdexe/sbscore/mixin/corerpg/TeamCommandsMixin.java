package io.github.iddqdexe.sbscore.mixin.corerpg;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Collection;

@Pseudo
@Mixin(targets = "dev.nightbeam.corerpg.quests.command.TeamCommands", remap = false)
abstract class TeamCommandsMixin {
	// Иначе Brigadier заменяет обработчики ванильных list и join <team> и добавляет leave без аргументов.
	@ModifyArg(method = "register", at = @At(value = "INVOKE", target =
			"Lcom/mojang/brigadier/CommandDispatcher;register(Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;)Lcom/mojang/brigadier/tree/LiteralCommandNode;"),
			index = 0, allow = 1)
	private static LiteralArgumentBuilder<CommandSourceStack> sbsCore$separatePartyActions(
			LiteralArgumentBuilder<CommandSourceStack> core) {
		var root = Commands.literal(core.getLiteral()).requires(core.getRequirement()).executes(core.getCommand());
		var party = Commands.literal("party");
		for (var child : core.getArguments()) {
			switch (child.getName()) {
				case "join", "leave", "list" -> party.then(child);
				default -> root.then(child);
			}
		}
		return root.then(party);
	}

	// В отличие от open_parties, исходные list и подсказки перебирают даже закрытые партии.
	@ModifyExpressionValue(method = {"list", "lambda$static$0"}, at = @At(value = "INVOKE", target =
			"Ldev/nightbeam/corerpg/quests/team/TeamManager;all()Ljava/util/Collection;"), require = 2)
	private static Collection<TeamAccess> sbsCore$visibleParties(Collection<TeamAccess> teams,
			CommandContext<CommandSourceStack> context) {
		var source = context.getSource();
		if (Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source)) return teams;
		var player = source.getPlayer();
		return teams.stream().filter(team -> team.sbsCore$isOpen()
				|| player != null && team.sbsCore$isMember(player.getUUID())).toList();
	}

	// info <team> выводит все ранги, приглашения и этапы. Посторонним достаточно списка.
	@ModifyExpressionValue(method = "info", at = @At(value = "INVOKE", target =
			"Ldev/nightbeam/corerpg/quests/team/TeamManager;find(Ljava/lang/String;)Ldev/nightbeam/corerpg/quests/team/Team;"))
	@Coerce
	private static Object sbsCore$privateDetails(@Coerce Object team, CommandContext<CommandSourceStack> context) {
		var source = context.getSource();
		if (Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source)) return team;
		var player = source.getPlayer();
		return player != null && team instanceof TeamAccess access && access.sbsCore$isMember(player.getUUID())
				? team : null;
	}
}
