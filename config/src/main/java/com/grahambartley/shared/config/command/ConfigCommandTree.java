package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ConfigCommandTree<S> {

  private final CommandTarget<S> target;

  public ConfigCommandTree(final CommandTarget<S> target) {
    this.target = target;
  }

  public void register(final CommandDispatcher<S> dispatcher, final List<String> aliases) {
    dispatcher.register(build());
    final CommandNode<S> root = dispatcher.getRoot().getChild(target.root());
    aliases.forEach(
        alias ->
            dispatcher.register(
                LiteralArgumentBuilder.<S>literal(alias)
                    .requires(root::canUse)
                    .executes(context -> run(root, context))
                    .redirect(root)));
  }

  private static <S> int run(final CommandNode<S> node, final CommandContext<S> context)
      throws CommandSyntaxException {
    if (node.getCommand() == null) {
      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
    }
    return node.getCommand().run(context);
  }

  public LiteralArgumentBuilder<S> build() {
    final LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.literal(target.root());
    return target
        .group()
        .map(name -> root.then(commands(LiteralArgumentBuilder.literal(name))))
        .orElseGet(() -> commands(root));
  }

  private LiteralArgumentBuilder<S> commands(final LiteralArgumentBuilder<S> node) {
    return switch (target.layout()) {
      case SECTIONS -> sections(node);
      case VERBS -> verbs(node);
      case KEYS -> keys(node);
    };
  }

  private LiteralArgumentBuilder<S> sections(final LiteralArgumentBuilder<S> node) {
    helpAndStatus(node);
    final LiteralArgumentBuilder<S> reset = resetWord();
    for (final DeclaredSection section : target.sections()) {
      final LiteralArgumentBuilder<S> sectionNode = LiteralArgumentBuilder.literal(section.id());
      final LiteralArgumentBuilder<S> resetSection =
          LiteralArgumentBuilder.<S>literal(section.id())
              .executes(context -> reset(context, section.settings()));
      for (final DeclaredSetting<?> setting : section.settings()) {
        sectionNode.then(settingNode(setting));
        resetSection.then(resetNode(setting));
      }
      node.then(sectionNode);
      reset.then(resetSection);
    }
    return node.then(reset);
  }

  private LiteralArgumentBuilder<S> keys(final LiteralArgumentBuilder<S> node) {
    helpAndStatus(node);
    final LiteralArgumentBuilder<S> reset =
        resetWord().executes(context -> reset(context, target.settings()));
    for (final DeclaredSetting<?> setting : target.settings()) {
      node.then(settingNode(setting));
      reset.then(resetNode(setting));
    }
    return node.then(reset);
  }

  private void helpAndStatus(final LiteralArgumentBuilder<S> node) {
    node.executes(this::help)
        .then(LiteralArgumentBuilder.<S>literal(DeclaredSection.STATUS).executes(this::status))
        .then(LiteralArgumentBuilder.<S>literal(DeclaredSection.HELP).executes(this::help));
  }

  private LiteralArgumentBuilder<S> resetWord() {
    return LiteralArgumentBuilder.<S>literal(DeclaredSection.RESET).requires(target::canEdit);
  }

  private LiteralArgumentBuilder<S> settingNode(final DeclaredSetting<?> setting) {
    return words(
        setting, last -> last.executes(context -> show(context, setting)).then(valueNode(setting)));
  }

  private LiteralArgumentBuilder<S> verbs(final LiteralArgumentBuilder<S> node) {
    final LiteralArgumentBuilder<S> get = LiteralArgumentBuilder.literal("get");
    final LiteralArgumentBuilder<S> set =
        LiteralArgumentBuilder.<S>literal("set").requires(target::canEdit);
    final LiteralArgumentBuilder<S> reset =
        resetWord()
            .then(
                LiteralArgumentBuilder.<S>literal(DeclaredSpec.EVERY_SETTING)
                    .executes(context -> reset(context, target.settings())));
    for (final DeclaredSetting<?> setting : target.settings()) {
      get.then(words(setting, last -> last.executes(context -> show(context, setting))));
      set.then(words(setting, last -> last.then(valueNode(setting))));
      reset.then(resetNode(setting));
    }
    return node.executes(this::status)
        .then(LiteralArgumentBuilder.<S>literal("list").executes(this::status))
        .then(get)
        .then(set)
        .then(reset);
  }

  private LiteralArgumentBuilder<S> words(
      final DeclaredSetting<?> setting, final UnaryOperator<LiteralArgumentBuilder<S>> atLast) {
    final List<String> words = setting.words();
    LiteralArgumentBuilder<S> node = atLast.apply(LiteralArgumentBuilder.literal(words.getLast()));
    for (final String word : words.subList(0, words.size() - 1).reversed()) {
      node = LiteralArgumentBuilder.<S>literal(word).then(node);
    }
    return node;
  }

  private LiteralArgumentBuilder<S> resetNode(final DeclaredSetting<?> setting) {
    return words(setting, last -> last.executes(context -> reset(context, List.of(setting))));
  }

  private RequiredArgumentBuilder<S, ?> valueNode(final DeclaredSetting<?> setting) {
    final RequiredArgumentBuilder<S, ?> value =
        RequiredArgumentBuilder.<S, Object>argument(
                ValueArguments.VALUE, cast(ValueArguments.type(setting.kind())))
            .requires(target::canEdit)
            .executes(context -> set(context, setting));
    ValueArguments.suggestions(target, setting).ifPresent(value::suggests);
    return value;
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
    final ValueArguments.Value<T> value = ValueArguments.read(target, context, setting);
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
    return showStatus(context.getSource());
  }

  int showStatus(final S source) {
    final SettingValues values = target.values(source);
    target.feedback(
        source,
        Text.translatable(Config.key("command.status"), Text.translatable(target.spec().titleKey()))
            .formatted(Formatting.YELLOW));
    int shown = 0;
    for (final DeclaredSetting<?> setting : target.settings()) {
      if (!setting.isHidden()) {
        target.feedback(source, line(setting, values));
        shown++;
      }
    }
    return shown;
  }

  private int help(final CommandContext<S> context) {
    final List<Text> lines = new ArrayList<>();
    final String root = target.path();
    final boolean keysOnly = target.layout() == CommandLayout.KEYS;
    final String setting = root + (keysOnly ? " <key>" : " <section> <key>");
    lines.add(usage(root + " " + DeclaredSection.STATUS, "command.help.status"));
    lines.add(usage(setting, "command.help.show"));
    if (target.canEdit(context.getSource())) {
      lines.add(usage(setting + " <" + ValueArguments.VALUE + ">", "command.help.set"));
      lines.add(
          keysOnly
              ? usage(root + " " + DeclaredSection.RESET + " [key]", "command.help.reset_keys")
              : usage(
                  root + " " + DeclaredSection.RESET + " <section> [key]", "command.help.reset"));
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

  private Text line(final DeclaredSetting<?> setting, final SettingValues values) {
    return Text.translatable(
        Config.key("command.value"),
        setting.label(),
        Text.literal(name(setting)).formatted(Formatting.GRAY),
        shown(setting, values));
  }

  private String name(final DeclaredSetting<?> setting) {
    final String words = String.join(" ", setting.words());
    return switch (target.layout()) {
      case SECTIONS -> setting.section().id() + " " + words;
      case VERBS, KEYS -> words;
    };
  }

  private static <T> Text shown(final DeclaredSetting<T> setting, final SettingValues values) {
    return setting.shown(values.get(setting));
  }
}
