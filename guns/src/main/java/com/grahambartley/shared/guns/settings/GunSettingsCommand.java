package com.grahambartley.shared.guns.settings;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class GunSettingsCommand {

  public static final String ROOT = "guns";
  public static final int PERMISSION = 2;
  static final String PREFIX = "commands.grahambartley_guns.";

  private static final DynamicCommandExceptionType UNKNOWN_GUN =
      new DynamicCommandExceptionType(id -> Text.translatable(PREFIX + "unknown_gun", id));
  private static final DynamicCommandExceptionType UNKNOWN_STAT =
      new DynamicCommandExceptionType(key -> Text.translatable(PREFIX + "unknown_stat", key));

  private static final SuggestionProvider<ServerCommandSource> GUNS =
      (context, builder) ->
          CommandSource.suggestIdentifiers(GunDefinitions.loaded().guns().keySet(), builder);
  private static final SuggestionProvider<ServerCommandSource> STATS =
      (context, builder) ->
          CommandSource.suggestMatching(Arrays.stream(GunStat.values()).map(GunStat::key), builder);

  private GunSettingsCommand() {}

  public static void register(final CommandDispatcher<ServerCommandSource> dispatcher) {
    dispatcher.register(
        CommandManager.literal(ROOT)
            .requires(source -> source.hasPermissionLevel(PERMISSION))
            .then(
                CommandManager.literal("settings")
                    .then(
                        CommandManager.literal("list")
                            .then(gun().executes(GunSettingsCommand::list)))
                    .then(
                        CommandManager.literal("get")
                            .then(gun().then(stat().executes(GunSettingsCommand::get))))
                    .then(
                        CommandManager.literal("set")
                            .then(
                                gun()
                                    .then(
                                        stat()
                                            .then(
                                                CommandManager.argument(
                                                        "value", DoubleArgumentType.doubleArg())
                                                    .executes(GunSettingsCommand::set)))))
                    .then(
                        CommandManager.literal("reset")
                            .then(
                                gun()
                                    .executes(GunSettingsCommand::resetGun)
                                    .then(stat().executes(GunSettingsCommand::resetStat))))));
  }

  public static double value(final Identifier gun, final GunStat stat) {
    return GunDefinitions.server()
        .gun(gun)
        .map(spec -> spec.stats().get(stat))
        .orElse(stat.defaultValue());
  }

  private static RequiredArgumentBuilder<ServerCommandSource, Identifier> gun() {
    return CommandManager.argument("gun", IdentifierArgumentType.identifier()).suggests(GUNS);
  }

  private static RequiredArgumentBuilder<ServerCommandSource, String> stat() {
    return CommandManager.argument("stat", StringArgumentType.word()).suggests(STATS);
  }

  private static Identifier gun(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier id = IdentifierArgumentType.getIdentifier(context, "gun");
    final Optional<GunSpec> spec = GunDefinitions.loaded().gun(id);
    if (spec.isEmpty()) {
      throw UNKNOWN_GUN.create(id);
    }
    return id;
  }

  private static GunStat stat(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final String key = StringArgumentType.getString(context, "stat");
    return GunStat.byKey(key).orElseThrow(() -> UNKNOWN_STAT.create(key));
  }

  private static int list(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier gun = gun(context);
    final Map<GunStat, Double> overridden =
        GunDefinitions.overrides().guns().getOrDefault(gun, Map.of());
    if (overridden.isEmpty()) {
      context
          .getSource()
          .sendFeedback(() -> Text.translatable(PREFIX + "none", gun.toString()), false);
      return 0;
    }
    overridden.forEach(
        (stat, value) ->
            context
                .getSource()
                .sendFeedback(
                    () -> Text.translatable(PREFIX + "value", gun.toString(), stat.key(), value),
                    false));
    return overridden.size();
  }

  private static int get(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier gun = gun(context);
    final GunStat stat = stat(context);
    final double value = value(gun, stat);
    context
        .getSource()
        .sendFeedback(
            () -> Text.translatable(PREFIX + "value", gun.toString(), stat.key(), value), false);
    return 1;
  }

  private static int set(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier gun = gun(context);
    final GunStat stat = stat(context);
    final double value = stat.clamp(DoubleArgumentType.getDouble(context, "value"));
    save(context, GunDefinitions.overrides().with(gun, stat, value));
    context
        .getSource()
        .sendFeedback(
            () -> Text.translatable(PREFIX + "set", gun.toString(), stat.key(), value), true);
    return 1;
  }

  private static int resetStat(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier gun = gun(context);
    final GunStat stat = stat(context);
    save(context, GunDefinitions.overrides().without(gun, stat));
    final double value = value(gun, stat);
    context
        .getSource()
        .sendFeedback(
            () -> Text.translatable(PREFIX + "reset", gun.toString(), stat.key(), value), true);
    return 1;
  }

  private static int resetGun(final CommandContext<ServerCommandSource> context)
      throws CommandSyntaxException {
    final Identifier gun = gun(context);
    save(context, GunDefinitions.overrides().without(gun));
    context
        .getSource()
        .sendFeedback(() -> Text.translatable(PREFIX + "reset_gun", gun.toString()), true);
    return 1;
  }

  private static void save(
      final CommandContext<ServerCommandSource> context, final GunOverrides next) {
    GunSettingsStore.save(context.getSource().getServer(), next);
  }
}
