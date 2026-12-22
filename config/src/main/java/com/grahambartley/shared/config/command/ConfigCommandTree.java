package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ConfigCommandTree<S> {

  private final CommandTarget<S> target;

  public ConfigCommandTree(final CommandTarget<S> target) {
    this.target = target;
  }

  public LiteralCommandNode<S> register(
      final CommandDispatcher<S> dispatcher, final List<String> aliases) {
    final LiteralCommandNode<S> root = dispatcher.register(build());
    aliases.forEach(
        alias ->
            dispatcher.register(
                LiteralArgumentBuilder.<S>literal(alias).executes(this::help).redirect(root)));
    return root;
  }

  public LiteralArgumentBuilder<S> build() {
    final LiteralArgumentBuilder<S> root =
        LiteralArgumentBuilder.<S>literal(target.root())
            .executes(this::help)
            .then(LiteralArgumentBuilder.<S>literal("status").executes(this::status))
            .then(LiteralArgumentBuilder.<S>literal("help").executes(this::help));
    final LiteralArgumentBuilder<S> reset =
        LiteralArgumentBuilder.<S>literal("reset").requires(target::canEdit);
    for (final DeclaredSection section : target.sections()) {
      final LiteralArgumentBuilder<S> sectionNode = LiteralArgumentBuilder.literal(section.id());
      final LiteralArgumentBuilder<S> resetSection =
          LiteralArgumentBuilder.<S>literal(section.id())
              .executes(context -> reset(context, section.settings()));
      for (final DeclaredSetting<?> setting : section.settings()) {
        sectionNode.then(settingNode(setting));
        resetSection.then(
            LiteralArgumentBuilder.<S>literal(setting.key())
                .executes(context -> reset(context, List.of(setting))));
      }
      root.then(sectionNode);
      reset.then(resetSection);
    }
    return root.then(reset);
  }

  private LiteralArgumentBuilder<S> settingNode(final DeclaredSetting<?> setting) {
    final RequiredArgumentBuilder<S, ?> value =
        RequiredArgumentBuilder.<S, Object>argument(
                ValueArguments.VALUE, cast(ValueArguments.type(setting.kind())))
            .requires(target::canEdit)
            .executes(context -> set(context, setting));
    ValueArguments.suggestions(target, setting).ifPresent(value::suggests);
    return LiteralArgumentBuilder.<S>literal(setting.key())
        .executes(context -> show(context, setting))
        .then(value);
  }

  @SuppressWarnings("unchecked")
  private static ArgumentType<Object> cast(final ArgumentType<?> type) {
    return (ArgumentType<Object>) type;
  }

  private int show(final CommandContext<S> context, final DeclaredSetting<?> setting) {
    final SettingValues values = target.values(context.getSource());
    target.feedback(context.getSource(), line(setting, values));
    target.feedback(context.getSource(), setting.hint().copy().formatted(Formatting.GRAY));
    return 1;
  }

  private <T> int set(final CommandContext<S> context, final DeclaredSetting<T> setting) {
    final ValueArguments.Value<T> value = ValueArguments.read(context, setting);
    if (value.refusal().isPresent()) {
      target.error(context.getSource(), value.refusal().get());
      return 0;
    }
    final Map<DeclaredSetting<?>, Object> edit = new LinkedHashMap<>();
    edit.put(setting, value.value().orElseThrow());
    return apply(context, edit);
  }

  private int reset(final CommandContext<S> context, final List<DeclaredSetting<?>> settings) {
    final Map<DeclaredSetting<?>, Object> edit = new LinkedHashMap<>();
    settings.forEach(setting -> edit.put(setting, setting.defaultValue()));
    return apply(context, edit);
  }

  private int apply(final CommandContext<S> context, final Map<DeclaredSetting<?>, Object> edit) {
    final EditOutcome outcome = target.edit(context.getSource(), edit);
    if (outcome instanceof EditOutcome.Rejected rejected) {
      target.error(context.getSource(), rejected.reason());
      return 0;
    }
    final EditOutcome.Accepted accepted = (EditOutcome.Accepted) outcome;
    for (final DeclaredSetting<?> setting : edit.keySet()) {
      target.feedback(
          context.getSource(),
          Text.translatable(
              Config.key("command.set"), setting.label(), shown(setting, accepted.values())));
      if (setting.needsRestart() && accepted.changed().contains(setting)) {
        target.feedback(
            context.getSource(),
            Text.translatable(Config.key("restart_required")).formatted(Formatting.GOLD));
      }
    }
    return Math.max(1, accepted.changed().size());
  }

  private int status(final CommandContext<S> context) {
    final SettingValues values = target.values(context.getSource());
    target.feedback(
        context.getSource(),
        Text.translatable(Config.key("command.status"), Text.translatable(target.spec().titleKey()))
            .formatted(Formatting.YELLOW));
    int shown = 0;
    for (final DeclaredSetting<?> setting : target.settings()) {
      if (!setting.isHidden()) {
        target.feedback(context.getSource(), line(setting, values));
        shown++;
      }
    }
    return shown;
  }

  private int help(final CommandContext<S> context) {
    final List<Text> lines = new ArrayList<>();
    final String root = "/" + target.root();
    lines.add(usage(root + " status", "command.help.status"));
    lines.add(usage(root + " <section> <key>", "command.help.show"));
    if (target.canEdit(context.getSource())) {
      lines.add(usage(root + " <section> <key> <value>", "command.help.set"));
      lines.add(usage(root + " reset <section> [key]", "command.help.reset"));
    }
    lines.forEach(line -> target.feedback(context.getSource(), line));
    return lines.size();
  }

  private static Text usage(final String command, final String descriptionKey) {
    return Text.literal(command)
        .formatted(Formatting.YELLOW)
        .append(Text.literal(" "))
        .append(Text.translatable(Config.key(descriptionKey)).formatted(Formatting.GRAY));
  }

  private static Text line(final DeclaredSetting<?> setting, final SettingValues values) {
    return Text.translatable(
        Config.key("command.value"),
        setting.label(),
        Text.literal(setting.section().id() + " " + setting.key()).formatted(Formatting.GRAY),
        shown(setting, values));
  }

  private static <T> Text shown(final DeclaredSetting<T> setting, final SettingValues values) {
    return setting.shown(values.get(setting));
  }
}
