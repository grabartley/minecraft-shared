package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.BoolKind;
import com.grahambartley.shared.config.spec.ChoiceKind;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.IntegerKind;
import com.grahambartley.shared.config.spec.SettingKind;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.text.Text;

final class ValueArguments {

  static final String VALUE = "value";

  private ValueArguments() {}

  static ArgumentType<?> type(final SettingKind<?> kind) {
    return switch (kind) {
      case BoolKind bool -> BoolArgumentType.bool();
      case IntegerKind integer -> IntegerArgumentType.integer();
      case DecimalKind decimal -> DoubleArgumentType.doubleArg();
      case ChoiceKind<?> choice -> StringArgumentType.word();
      case IdentifierListKind list -> StringArgumentType.greedyString();
    };
  }

  static <S> Optional<SuggestionProvider<S>> suggestions(
      final CommandTarget<S> target, final DeclaredSetting<?> setting) {
    return switch (setting.kind()) {
      case ChoiceKind<?> choice ->
          Optional.of(
              (context, builder) ->
                  suggest(builder, choice.suggestions().stream(), builder.getRemaining()));
      case IdentifierListKind list ->
          Optional.of(
              (context, builder) -> {
                final String remaining = builder.getRemaining();
                final int last =
                    Math.max(remaining.lastIndexOf(','), remaining.lastIndexOf(' ')) + 1;
                final SuggestionsBuilder offset = builder.createOffset(builder.getStart() + last);
                final Stream<String> ids =
                    Stream.concat(
                        Stream.of(IdentifierListKind.NONE),
                        target
                            .registryIds(context.getSource(), list.registry())
                            .map(Object::toString)
                            .sorted());
                return suggest(offset, ids, remaining.substring(last));
              });
      default -> Optional.empty();
    };
  }

  static <S, T> Value<T> read(final CommandContext<S> context, final DeclaredSetting<T> setting) {
    final Object raw =
        switch (setting.kind()) {
          case BoolKind bool -> BoolArgumentType.getBool(context, VALUE);
          case IntegerKind integer -> IntegerArgumentType.getInteger(context, VALUE);
          case DecimalKind decimal -> DoubleArgumentType.getDouble(context, VALUE);
          case ChoiceKind<?> choice -> StringArgumentType.getString(context, VALUE);
          case IdentifierListKind list -> StringArgumentType.getString(context, VALUE);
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
    return Text.translatable(Config.key("command.unreadable_ids"), text);
  }

  private static CompletableFuture<Suggestions> suggest(
      final SuggestionsBuilder builder, final Stream<String> options, final String typed) {
    final String lower = typed.toLowerCase(Locale.ROOT);
    options.filter(option -> option.startsWith(lower)).forEach(builder::suggest);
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
