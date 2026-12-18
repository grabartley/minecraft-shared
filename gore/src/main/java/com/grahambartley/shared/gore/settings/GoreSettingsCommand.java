package com.grahambartley.shared.gore.settings;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class GoreSettingsCommand {

  static final String PREFIX = "commands.grahambartley_gore.settings.";
  static final String VALUE = "value";

  private GoreSettingsCommand() {}

  public static LiteralArgumentBuilder<ServerCommandSource> node() {
    final LiteralArgumentBuilder<ServerCommandSource> get = CommandManager.literal("get");
    final LiteralArgumentBuilder<ServerCommandSource> set = CommandManager.literal("set");
    final LiteralArgumentBuilder<ServerCommandSource> reset =
        CommandManager.literal("reset").executes(GoreSettingsCommand::resetAll);
    for (final GoreSetting setting : GoreSetting.values()) {
      get.then(CommandManager.literal(setting.key()).executes(context -> get(context, setting)));
      set.then(
          CommandManager.literal(setting.key())
              .then(argument(setting).executes(context -> set(context, setting))));
      reset.then(
          CommandManager.literal(setting.key()).executes(context -> reset(context, setting)));
    }
    return CommandManager.literal("settings")
        .executes(GoreSettingsCommand::list)
        .then(get)
        .then(set)
        .then(reset);
  }

  private static RequiredArgumentBuilder<ServerCommandSource, ?> argument(
      final GoreSetting setting) {
    return setting.flag()
        ? CommandManager.argument(VALUE, BoolArgumentType.bool())
        : CommandManager.argument(VALUE, IntegerArgumentType.integer(setting.min(), setting.max()));
  }

  static int value(final CommandContext<ServerCommandSource> context, final GoreSetting setting) {
    return setting.flag()
        ? BoolArgumentType.getBool(context, VALUE) ? 1 : 0
        : IntegerArgumentType.getInteger(context, VALUE);
  }

  private static int list(final CommandContext<ServerCommandSource> context) {
    for (final GoreSetting setting : GoreSetting.values()) {
      get(context, setting);
    }
    return GoreSetting.values().length;
  }

  private static int get(
      final CommandContext<ServerCommandSource> context, final GoreSetting setting) {
    final String shown = setting.shown(GoreSettingsStore.current().get(setting));
    context
        .getSource()
        .sendFeedback(() -> Text.translatable(PREFIX + "value", setting.key(), shown), false);
    return 1;
  }

  private static int set(
      final CommandContext<ServerCommandSource> context, final GoreSetting setting) {
    final GoreSettings next = GoreSettingsStore.current().with(setting, value(context, setting));
    GoreSettingsStore.save(context.getSource().getServer(), next);
    final String shown = setting.shown(next.get(setting));
    context
        .getSource()
        .sendFeedback(() -> Text.translatable(PREFIX + "set", setting.key(), shown), true);
    return 1;
  }

  private static int reset(
      final CommandContext<ServerCommandSource> context, final GoreSetting setting) {
    final GoreSettings next =
        GoreSettingsStore.current().with(setting, GoreSettings.DEFAULT.get(setting));
    GoreSettingsStore.save(context.getSource().getServer(), next);
    final String shown = setting.shown(next.get(setting));
    context
        .getSource()
        .sendFeedback(() -> Text.translatable(PREFIX + "reset", setting.key(), shown), true);
    return 1;
  }

  private static int resetAll(final CommandContext<ServerCommandSource> context) {
    GoreSettingsStore.save(context.getSource().getServer(), GoreSettings.DEFAULT);
    context.getSource().sendFeedback(() -> Text.translatable(PREFIX + "reset_all"), true);
    return 1;
  }
}
