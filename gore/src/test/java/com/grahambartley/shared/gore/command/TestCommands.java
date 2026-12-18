package com.grahambartley.shared.gore.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

public final class TestCommands {

  private TestCommands() {}

  public static boolean runs(final String command, final int level) {
    final CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
    GoreCommand.register(dispatcher);
    final ServerCommandSource source =
        new ServerCommandSource(
            CommandOutput.DUMMY,
            Vec3d.ZERO,
            Vec2f.ZERO,
            null,
            level,
            "test",
            Text.empty(),
            null,
            null);
    final ParseResults<ServerCommandSource> parsed = dispatcher.parse(command, source);
    return !parsed.getReader().canRead()
        && parsed.getExceptions().isEmpty()
        && parsed.getContext().build(command).getCommand() != null;
  }
}
