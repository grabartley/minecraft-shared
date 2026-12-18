package com.grahambartley.shared.gore.command;

import com.grahambartley.shared.gore.settings.GoreSettingsCommand;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

public final class GoreCommand {

  public static final String ROOT = "gore";
  public static final int PERMISSION = 2;

  private GoreCommand() {}

  public static void register(final CommandDispatcher<ServerCommandSource> dispatcher) {
    dispatcher.register(
        CommandManager.literal(ROOT)
            .requires(source -> source.hasPermissionLevel(PERMISSION))
            .then(BodyCommand.node())
            .then(GoreSettingsCommand.node()));
  }
}
