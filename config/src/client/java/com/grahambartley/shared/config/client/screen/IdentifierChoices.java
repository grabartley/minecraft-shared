package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierFlagsKind;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class IdentifierChoices<T> {

  private final RegistryKey<? extends Registry<?>> registry;
  private final List<Choice> options;
  private final Choice unset;
  private final Function<Map<Identifier, Choice>, T> value;
  private final List<Identifier> pinned;
  private final Map<Identifier, Choice> chosen = new TreeMap<>();

  private IdentifierChoices(
      final RegistryKey<? extends Registry<?>> registry,
      final List<Choice> options,
      final Choice unset,
      final Function<Map<Identifier, Choice>, T> value,
      final List<Identifier> pinned) {
    this.registry = registry;
    this.options = options;
    this.unset = unset;
    this.value = value;
    this.pinned = pinned;
  }

  @SuppressWarnings("unchecked")
  static <T> IdentifierChoices<T> of(final DeclaredSetting<T> setting, final T value) {
    return switch (setting.kind()) {
      case IdentifierListKind list ->
          (IdentifierChoices<T>) list(list.registry(), (List<Identifier>) value);
      case IdentifierFlagsKind flags ->
          (IdentifierChoices<T>) flags(flags.registry(), (Map<Identifier, Boolean>) value);
      default -> throw new IllegalArgumentException("No list of ids for " + setting.id());
    };
  }

  private static IdentifierChoices<List<Identifier>> list(
      final RegistryKey<? extends Registry<?>> registry, final List<Identifier> ids) {
    final IdentifierChoices<List<Identifier>> choices =
        new IdentifierChoices<>(
            registry,
            List.of(Choice.ON, Choice.OFF),
            Choice.OFF,
            chosen -> IdentifierListKind.of(chosen.keySet()),
            List.of());
    ids.forEach(id -> choices.set(id, Choice.ON));
    return choices;
  }

  private static IdentifierChoices<Map<Identifier, Boolean>> flags(
      final RegistryKey<? extends Registry<?>> registry, final Map<Identifier, Boolean> flags) {
    final IdentifierChoices<Map<Identifier, Boolean>> choices =
        new IdentifierChoices<>(
            registry,
            List.of(Choice.DEFAULT, Choice.ON, Choice.OFF),
            Choice.DEFAULT,
            chosen ->
                IdentifierFlagsKind.of(
                    chosen.entrySet().stream()
                        .collect(
                            Collectors.toMap(
                                Map.Entry::getKey, entry -> entry.getValue() == Choice.ON))),
            flags.keySet().stream().sorted().toList());
    flags.forEach((id, on) -> choices.set(id, on ? Choice.ON : Choice.OFF));
    return choices;
  }

  static boolean matches(final String search, final Text name, final Identifier id) {
    final String wanted = search.strip().toLowerCase(Locale.ROOT);
    return id.toString().contains(wanted)
        || name.getString().toLowerCase(Locale.ROOT).contains(wanted);
  }

  RegistryKey<? extends Registry<?>> registry() {
    return registry;
  }

  List<Choice> options() {
    return options;
  }

  int count() {
    return chosen.size();
  }

  List<Identifier> rows(final Stream<Identifier> known) {
    return Stream.concat(pinned.stream(), Stream.concat(chosen.keySet().stream(), known).sorted())
        .distinct()
        .toList();
  }

  Choice get(final Identifier id) {
    return chosen.getOrDefault(id, unset);
  }

  void set(final Identifier id, final Choice choice) {
    if (choice == unset) {
      chosen.remove(id);
    } else {
      chosen.put(id, choice);
    }
  }

  T value() {
    return value.apply(chosen);
  }

  enum Choice {
    DEFAULT,
    ON,
    OFF;

    Text text() {
      return switch (this) {
        case DEFAULT -> Text.translatable(Config.key("list.default"));
        case ON -> ScreenTexts.ON;
        case OFF -> ScreenTexts.OFF;
      };
    }
  }
}
