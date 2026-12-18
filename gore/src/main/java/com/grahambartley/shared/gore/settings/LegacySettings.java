package com.grahambartley.shared.gore.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public record LegacySettings(String file, String section, Map<String, GoreSetting> keys) {

  public LegacySettings {
    keys = Map.copyOf(keys);
  }

  public static LegacySettings of(
      final String file, final String section, final Map<String, String> keys) {
    final Map<String, GoreSetting> settings =
        keys.entrySet().stream()
            .collect(
                Collectors.toMap(
                    Map.Entry::getKey,
                    entry ->
                        GoreSetting.byKey(entry.getValue())
                            .orElseThrow(
                                () ->
                                    new IllegalArgumentException(
                                        "No gore setting named " + entry.getValue()))));
    return new LegacySettings(file, section, settings);
  }

  public GoreSettings read(final JsonObject root, final GoreSettings into) {
    final JsonElement found = root.get(section);
    if (found == null || !found.isJsonObject()) {
      return into;
    }
    final JsonObject values = found.getAsJsonObject();
    GoreSettings settings = into;
    for (final Map.Entry<String, GoreSetting> key : keys.entrySet()) {
      final Optional<Integer> value = number(values.get(key.getKey()), key.getValue());
      if (value.isPresent()) {
        settings = settings.with(key.getValue(), value.get());
      }
    }
    return settings;
  }

  private static Optional<Integer> number(final JsonElement element, final GoreSetting setting) {
    if (!(element instanceof JsonPrimitive primitive)) {
      return Optional.empty();
    }
    if (setting.flag() && primitive.isBoolean()) {
      return Optional.of(primitive.getAsBoolean() ? 1 : 0);
    }
    if (!setting.flag() && primitive.isNumber()) {
      return Optional.of((int) Math.round(primitive.getAsDouble()));
    }
    return Optional.empty();
  }
}
