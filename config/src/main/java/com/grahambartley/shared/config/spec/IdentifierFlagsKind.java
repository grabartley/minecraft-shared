package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.spec.IdentifierListKind.WhenEmpty;
import com.grahambartley.shared.config.value.Figures;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record IdentifierFlagsKind(RegistryKey<? extends Registry<?>> registry)
    implements SettingKind<Map<Identifier, Boolean>> {

  public static final String SEPARATOR = "=";
  private static final BoolKind FLAG = new BoolKind();

  public static Map<Identifier, Boolean> of(final Map<Identifier, Boolean> flags) {
    return Collections.unmodifiableMap(new TreeMap<>(flags));
  }

  @Override
  public Optional<Map<Identifier, Boolean>> fromJson(final JsonElement json) {
    if (!json.isJsonObject()) {
      return Optional.empty();
    }
    return Optional.of(of(read(json).flags()));
  }

  @Override
  public List<String> unusable(final JsonElement json) {
    return read(json).unusable();
  }

  private static Entries read(final JsonElement json) {
    final Entries entries = new Entries(new TreeMap<>(), new ArrayList<>());
    json.getAsJsonObject()
        .entrySet()
        .forEach(
            entry -> {
              final Identifier id = Identifier.tryParse(entry.getKey());
              final Optional<Boolean> on = FLAG.fromJson(entry.getValue());
              if (id == null
                  || !IdentifierListKind.named(id)
                  || on.isEmpty()
                  || !add(entries.flags(), id, on.get())) {
                entries.unusable().add(entry.getKey());
              }
            });
    return entries;
  }

  private static boolean add(
      final Map<Identifier, Boolean> flags, final Identifier id, final boolean on) {
    final Boolean earlier = flags.putIfAbsent(id, on);
    return earlier == null || earlier == on;
  }

  @Override
  public JsonElement toJson(final Map<Identifier, Boolean> value) {
    final JsonObject json = new JsonObject();
    of(value).forEach((id, on) -> json.addProperty(id.toString(), on));
    return json;
  }

  @Override
  public Map<Identifier, Boolean> normalise(final Map<Identifier, Boolean> value) {
    return of(
        of(value).entrySet().stream()
            .filter(entry -> IdentifierListKind.named(entry.getKey()))
            .limit(ConfigWire.MAX_IDS)
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
  }

  @Override
  public Optional<Text> problem(final Map<Identifier, Boolean> value, final SettingUnit unit) {
    return IdentifierListKind.problem(value.keySet());
  }

  @Override
  public Optional<Map<Identifier, Boolean>> parse(final String text) {
    final String trimmed = text.strip();
    if (trimmed.equals(WhenEmpty.HOLDS_NONE.word())) {
      return Optional.of(Map.of());
    }
    final Map<Identifier, Boolean> flags = new TreeMap<>();
    for (final String part : trimmed.split(IdentifierListKind.BETWEEN_IDS)) {
      final String[] sides = part.split(SEPARATOR, -1);
      final Identifier id =
          sides.length != 2 || sides[0].isEmpty() ? null : Identifier.tryParse(sides[0]);
      final Optional<Boolean> on = id == null ? Optional.empty() : FLAG.parse(sides[1]);
      if (on.isEmpty() || !add(flags, id, on.get())) {
        return Optional.empty();
      }
    }
    return Optional.of(of(flags));
  }

  @Override
  public String text(final Map<Identifier, Boolean> value) {
    return value.isEmpty() ? WhenEmpty.HOLDS_NONE.word() : String.join(",", parts(value));
  }

  @Override
  public Text shown(
      final Map<Identifier, Boolean> value, final SettingUnit unit, final String langStem) {
    return value.isEmpty()
        ? WhenEmpty.HOLDS_NONE.chosen(0)
        : Text.literal(String.join(", ", parts(value)));
  }

  private static List<String> parts(final Map<Identifier, Boolean> value) {
    final List<String> parts = new ArrayList<>();
    of(value).forEach((id, on) -> parts.add(id + SEPARATOR + on));
    return parts;
  }

  @Override
  public Text hint(
      final Map<Identifier, Boolean> defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.defaultHint(WhenEmpty.HOLDS_NONE.chosen(defaultValue.size()));
  }

  @Override
  public WireValue toWire(final Map<Identifier, Boolean> value) {
    return new WireValue.Flags(value);
  }

  @Override
  public Optional<Map<Identifier, Boolean>> fromWire(final WireValue value) {
    return value instanceof WireValue.Flags flags
        ? Optional.of(of(flags.value()))
        : Optional.empty();
  }

  private record Entries(Map<Identifier, Boolean> flags, List<String> unusable) {}
}
