package com.grahambartley.shared.gore.command;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class BodyCommand {

  static final String TARGETS = "targets";
  static final String PART = "part";
  static final String PREFIX = "commands.grahambartley_gore.body.";

  private BodyCommand() {}

  public static LiteralArgumentBuilder<ServerCommandSource> node() {
    return CommandManager.literal("body")
        .then(
            CommandManager.literal("cut")
                .then(
                    CommandManager.argument(TARGETS, EntityArgumentType.entities())
                        .then(
                            CommandManager.argument(PART, StringArgumentType.word())
                                .suggests(
                                    (context, builder) ->
                                        CommandSource.suggestMatching(
                                            BodyPart.limbs().stream().map(BodyPart::asString),
                                            builder))
                                .executes(BodyCommand::cut))))
        .then(
            CommandManager.literal("restore")
                .then(
                    CommandManager.argument(TARGETS, EntityArgumentType.entities())
                        .executes(BodyCommand::restore)));
  }

  public static Optional<BodyPart> limb(final String name) {
    return BodyPart.named(name).filter(BodyPart::limb);
  }

  private static int cut(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final ServerCommandSource source = context.getSource();
    final String name = StringArgumentType.getString(context, PART);
    final Optional<BodyPart> part = limb(name);
    if (part.isEmpty()) {
      source.sendError(Text.translatable(PREFIX + "unknown_part", name));
      return 0;
    }
    int count = 0;
    for (final Entity entity : EntityArgumentType.getEntities(context, TARGETS)) {
      if (entity instanceof LivingEntity living && !Bodies.missing(living, part.get())) {
        Bodies.sever(living, part.get());
        count++;
        Gore.LOGGER.info(
            "{} used /gore body cut {} on {}", source.getName(), name, living.getUuidAsString());
      }
    }
    return report(source, count, PREFIX + "cut");
  }

  private static int restore(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final ServerCommandSource source = context.getSource();
    int count = 0;
    for (final Entity entity : EntityArgumentType.getEntities(context, TARGETS)) {
      if (entity instanceof LivingEntity living && !Bodies.state(living).whole()) {
        Bodies.restore(living);
        count++;
        Gore.LOGGER.info(
            "{} used /gore body restore on {}", source.getName(), living.getUuidAsString());
      }
    }
    return report(source, count, PREFIX + "restored");
  }

  private static int report(final ServerCommandSource source, final int count, final String key) {
    if (count == 0) {
      source.sendError(Text.translatable(PREFIX + "none"));
    } else {
      source.sendFeedback(() -> Text.translatable(key, count), true);
    }
    return count;
  }
}
