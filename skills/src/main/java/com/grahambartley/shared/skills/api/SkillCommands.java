package com.grahambartley.shared.skills.api;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class SkillCommands {

  private static final int PERMISSION_LEVEL = 2;
  private static final String PLAYER = "player";
  private static final String AMOUNT = "amount";

  private SkillCommands() {}

  public static LiteralArgumentBuilder<ServerCommandSource> add(
      final LiteralArgumentBuilder<ServerCommandSource> parent, final SkillPool pool) {
    return parent.then(points(pool)).then(reset(pool));
  }

  private static LiteralArgumentBuilder<ServerCommandSource> points(final SkillPool pool) {
    return CommandManager.literal("points")
        .requires(source -> source.hasPermissionLevel(PERMISSION_LEVEL))
        .then(
            CommandManager.argument(PLAYER, EntityArgumentType.player())
                .then(
                    CommandManager.argument(
                            AMOUNT, IntegerArgumentType.integer(1, PoolProgress.MAX_POINTS))
                        .executes(context -> givePoints(context, pool))));
  }

  private static LiteralArgumentBuilder<ServerCommandSource> reset(final SkillPool pool) {
    return CommandManager.literal("reset")
        .requires(source -> source.hasPermissionLevel(PERMISSION_LEVEL))
        .then(
            CommandManager.argument(PLAYER, EntityArgumentType.player())
                .executes(context -> forgetAll(context, pool)));
  }

  private static int givePoints(
      final CommandContext<ServerCommandSource> context, final SkillPool pool)
      throws CommandSyntaxException {
    final ServerPlayerEntity player = EntityArgumentType.getPlayer(context, PLAYER);
    final int amount = IntegerArgumentType.getInteger(context, AMOUNT);
    PlayerSkills.givePoints(player, pool, amount);
    context
        .getSource()
        .sendFeedback(
            () -> Text.translatable("gb_skills.command.points", amount, player.getDisplayName()),
            true);
    return amount;
  }

  private static int forgetAll(
      final CommandContext<ServerCommandSource> context, final SkillPool pool)
      throws CommandSyntaxException {
    final ServerPlayerEntity player = EntityArgumentType.getPlayer(context, PLAYER);
    PlayerSkills.forgetAll(player, pool);
    context
        .getSource()
        .sendFeedback(
            () -> Text.translatable("gb_skills.command.reset", player.getDisplayName()), true);
    return 1;
  }
}
