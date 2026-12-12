package mekanism.port.neo.event;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;

public record RegisterCommandsEvent(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> getDispatcher, CommandBuildContext getBuildContext) {}
