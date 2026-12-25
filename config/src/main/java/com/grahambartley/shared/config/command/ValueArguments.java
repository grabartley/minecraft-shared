package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.BoolKind;
import com.grahambartley.shared.config.spec.ChoiceKind;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierFlagsKind;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.IntegerKind;
import com.grahambartley.shared.config.spec.RuntimeChoiceKind;
import com.grahambartley.shared.config.spec.SettingKind;
import com.grahambartley.shared.config.spec.WhenEmpty;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;

final class ValueArguments {

  static final String VALUE = "new_value";

  private ValueArguments() {}

  static ArgumentType<?> type(final SettingKind<?> kind) {
    return switch (kind) {
      case BoolKind bool -> BoolArgumentType.bool();
      case IntegerKind integer -> IntegerArgumentType.integer();
      case DecimalKind decimal -> DoubleArgumentType.doubleArg();
      case ChoiceKind<?> choice -> StringArgumentType.word();
      case RuntimeChoiceKind names -> StringArgumentType.greedyString();
      case IdentifierListKind list -> StringArgumentType.greedyString();
      case IdentifierFlagsKind flags -> StringArgumentType.greedyString();
    };
  }

  static <S> Optional<SuggestionProvider<S>> suggestions(
      final CommandTarget<S> target, final DeclaredSetting<?> setting) {
    return switch (setting.kind()) {
      case IntegerKind integer ->
          Optional.of(
              (context, builder) ->
                  figures(builder, integer.suggestions((Integer) setting.defaultValue())));
      case DecimalKind decimal ->
          Optional.of(
              (context, builder) ->
                  figures(builder, decimal.suggestions((Double) setting.defaultValue())));
      case ChoiceKind<?> choice ->
          Optional.of(
              (context, builder) ->
                  suggest(builder, choice.suggestions().stream(), builder.getRemaining()));
      case RuntimeChoiceKind names ->
          Optional.of(
              (context, builder) ->
                  suggest(
                      builder,
                      Stream.concat(names.suggestions().stream(), target.names(setting).stream()),
                      builder.getRemaining()));
      case IdentifierListKind list ->
          Optional.of(
              (context, builder) ->
                  lastPart(
                      builder,
                      ids(
                          target,
                          context,
                          list.registry(),
                          list.whenEmpty(),
                          builder.getRemaining())));
      case IdentifierFlagsKind flags ->
          Optional.of(
              (context, builder) -> {
                final int split = builder.getRemaining().lastIndexOf(IdentifierFlagsKind.SEPARATOR);
                final int last = lastPart(builder.getRemaining());
                if (split < last) {
                  return lastPart(
                      builder,
                      ids(
                          target,
                          context,
                          flags.registry(),
                          WhenEmpty.HOLDS_NONE,
                          builder.getRemaining()));
                }
                return suggest(
                    builder.createOffset(builder.getStart() + split + 1),
                    new BoolKind().suggestions().stream(),
                    builder.getRemaining().substring(split + 1));
              });
      case BoolKind bool -> Optional.empty();
    };
  }

  private static CompletableFuture<Suggestions> figures(
      final SuggestionsBuilder builder, final List<String> lowestFirst) {
    final StringRange range = StringRange.between(builder.getStart(), builder.getInput().length());
    final String typed = builder.getRemaining();
    return CompletableFuture.completedFuture(
        new Suggestions(
            range,
            lowestFirst.stream()
                .filter(figure -> figure.startsWith(typed) && !figure.equals(typed))
                .map(figure -> new Suggestion(range, figure))
                .toList()));
  }

  private static int lastPart(final String typed) {
    return Math.max(typed.lastIndexOf(','), typed.lastIndexOf(' ')) + 1;
  }

  private static CompletableFuture<Suggestions> lastPart(
      final SuggestionsBuilder builder, final Stream<String> options) {
    final int last = lastPart(builder.getRemaining());
    return suggest(
        builder.createOffset(builder.getStart() + last),
        options,
        builder.getRemaining().substring(last));
  }

  private static <S> Stream<String> ids(
      final CommandTarget<S> target,
      final CommandContext<S> context,
      final RegistryKey<? extends Registry<?>> registry,
      final WhenEmpty whenEmpty,
      final String typed) {
    final Stream<String> ids =
        target.registryIds(context.getSource(), registry).map(Object::toString).sorted();
    return lastPart(typed) == 0 ? Stream.concat(Stream.of(whenEmpty.word()), ids) : ids;
  }

  static <S, T> Value<T> read(
      final CommandTarget<S> target,
      final CommandContext<S> context,
      final DeclaredSetting<T> setting) {
    final Object raw =
        switch (setting.kind()) {
          case BoolKind bool -> BoolArgumentType.getBool(context, VALUE);
          case IntegerKind integer -> IntegerArgumentType.getInteger(context, VALUE);
          case DecimalKind decimal -> DoubleArgumentType.getDouble(context, VALUE);
          case ChoiceKind<?> choice -> StringArgumentType.getString(context, VALUE);
          case RuntimeChoiceKind names ->
              names.typed(StringArgumentType.getString(context, VALUE), target.names(setting));
          case IdentifierListKind list -> StringArgumentType.getString(context, VALUE);
          case IdentifierFlagsKind flags -> StringArgumentType.getString(context, VALUE);
        };
    if (raw instanceof String text) {
      return setting
          .kind()
          .parse(text)
          .map(Value::of)
          .orElseGet(() -> Value.refused(unreadable(setting, text)));
    }
    return Value.of(setting.cast(raw));
  }

  private static Text unreadable(final DeclaredSetting<?> setting, final String text) {
    if (setting.kind() instanceof ChoiceKind<?> choice) {
      return Text.translatable(
          Config.key("command.unknown_choice"), text, String.join(", ", choice.suggestions()));
    }
    return Text.translatable(
        Config.key(
            switch (setting.kind()) {
              case IdentifierFlagsKind flags -> "command.unusable_flags";
              case IdentifierListKind list when list.whenEmpty() == WhenEmpty.ALLOWS_ALL ->
                  "command.unreadable_allow_list";
              default -> "command.unreadable_ids";
            }),
        text);
  }

  private static CompletableFuture<Suggestions> suggest(
      final SuggestionsBuilder builder, final Stream<String> options, final String typed) {
    final String lower = typed.toLowerCase(Locale.ROOT);
    options
        .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower))
        .forEach(builder::suggest);
    return builder.buildFuture();
  }

  record Value<T>(Optional<T> value, Optional<Text> refusal) {

    static <T> Value<T> of(final T value) {
      return new Value<>(Optional.of(value), Optional.empty());
    }

    static <T> Value<T> refused(final Text reason) {
      return new Value<>(Optional.empty(), Optional.of(reason));
    }
  }
}
