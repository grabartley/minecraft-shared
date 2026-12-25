package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierFlagsKind;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.IdentifierListKind.WhenEmpty;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

final class IdentifierChoices<T> {

  private final RegistryKey<? extends Registry<?>> registry;
  private final List<Choice> options;
  private final Choice unset;
  private final Function<Map<Identifier, Choice>, T> value;
  private final List<Identifier> pinned;
  private final WhenEmpty whenEmpty;
  private final Map<Identifier, Choice> chosen = new TreeMap<>();
  private boolean allowsAll;

  private IdentifierChoices(
      final RegistryKey<? extends Registry<?>> registry,
      final List<Choice> options,
      final Choice unset,
      final Function<Map<Identifier, Choice>, T> value,
      final List<Identifier> pinned,
      final WhenEmpty whenEmpty) {
    this.registry = registry;
    this.options = options;
    this.unset = unset;
    this.value = value;
    this.pinned = pinned;
    this.whenEmpty = whenEmpty;
  }

  @SuppressWarnings("unchecked")
  static <T> IdentifierChoices<T> of(final DeclaredSetting<T> setting, final T value) {
    return switch (setting.kind()) {
      case IdentifierListKind list -> (IdentifierChoices<T>) list(list, (List<Identifier>) value);
      case IdentifierFlagsKind flags ->
          (IdentifierChoices<T>) flags(flags.registry(), (Map<Identifier, Boolean>) value);
      default -> throw new IllegalArgumentException("No list of ids for " + setting.id());
    };
  }

  private static IdentifierChoices<List<Identifier>> list(
      final IdentifierListKind kind, final List<Identifier> ids) {
    final IdentifierChoices<List<Identifier>> choices =
        new IdentifierChoices<>(
            kind.registry(),
            List.of(Choice.ON, Choice.OFF),
            Choice.OFF,
            chosen -> IdentifierListKind.of(chosen.keySet()),
            List.of(),
            kind.whenEmpty());
    ids.forEach(id -> choices.set(id, Choice.ON));
    choices.allowsAll = choices.canAllowAll() && ids.isEmpty();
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
            flags.keySet().stream().sorted().toList(),
            WhenEmpty.HOLDS_NONE);
    flags.forEach((id, on) -> choices.set(id, on ? Choice.ON : Choice.OFF));
    return choices;
  }

  static boolean matches(final String search, final Text name, final Identifier id) {
    final String wanted = search.strip().toLowerCase(Locale.ROOT);
    return id.toString().contains(wanted)
        || name.getString().toLowerCase(Locale.ROOT).contains(wanted);
  }

  static Text name(final RegistryKey<? extends Registry<?>> registry, final Identifier id) {
    final String path = registry.getValue().getPath();
    return Text.translatableWithFallback(
        Util.createTranslationKey(path.substring(path.lastIndexOf('/') + 1), id), id.toString());
  }

  RegistryKey<? extends Registry<?>> registry() {
    return registry;
  }

  List<Choice> options() {
    return options;
  }

  Text summary() {
    return whenEmpty.chosen(allowsAll ? 0 : chosen.size());
  }

  boolean canAllowAll() {
    return whenEmpty == WhenEmpty.ALLOWS_ALL;
  }

  boolean allowsAll() {
    return allowsAll;
  }

  void allowAll(final boolean all) {
    if (!canAllowAll()) {
      throw new IllegalStateException("This list cannot allow every id");
    }
    allowsAll = all;
  }

  Optional<Text> problem() {
    return canAllowAll() && !allowsAll && chosen.isEmpty()
        ? Optional.of(Text.translatable(Config.key("reason.nothing_allowed")))
        : Optional.empty();
  }

  List<Identifier> rows(final Stream<Identifier> known) {
    return Stream.concat(pinned.stream(), Stream.concat(chosen.keySet().stream(), known).sorted())
        .distinct()
        .toList();
  }

  Choice get(final Identifier id) {
    return allowsAll ? Choice.ON : chosen.getOrDefault(id, unset);
  }

  void set(final Identifier id, final Choice choice) {
    if (choice == unset) {
      chosen.remove(id);
    } else {
      chosen.put(id, choice);
    }
  }

  T value() {
    return value.apply(allowsAll ? Map.of() : chosen);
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
