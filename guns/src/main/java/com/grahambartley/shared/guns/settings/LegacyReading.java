package com.grahambartley.shared.guns.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.LegacySettings;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunOverrides;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

final class LegacyReading {

  private LegacyReading() {}

  static GunOverrides read(
      final LegacySettings settings,
      final JsonObject root,
      final GunData data,
      final GunOverrides into) {
    final JsonElement found = root.get(settings.section());
    if (found == null || !found.isJsonObject()) {
      return into;
    }
    final Map<String, Double> numbers = numbers(found.getAsJsonObject());
    GunOverrides overrides = into;
    for (final Map.Entry<String, List<LegacySettings.Target>> key : settings.keys().entrySet()) {
      final Double value = numbers.get(key.getKey());
      if (value == null) {
        continue;
      }
      for (final LegacySettings.Target target : key.getValue()) {
        overrides = moved(overrides, data, target.gun(), target.stat(), value * target.scale());
      }
    }
    for (final LegacySettings.Computed computed : settings.computed()) {
      overrides =
          moved(
              overrides,
              data,
              computed.gun(),
              computed.stat(),
              computed.value().applyAsDouble(numbers));
    }
    return overrides;
  }

  private static GunOverrides moved(
      final GunOverrides overrides,
      final GunData data,
      final Identifier gun,
      final GunStat stat,
      final double value) {
    final double clamped = stat.clamp(value);
    return data.gun(gun).filter(spec -> spec.stats().get(stat) != clamped).isPresent()
        ? overrides.with(gun, stat, clamped)
        : overrides;
  }

  private static Map<String, Double> numbers(final JsonObject values) {
    final Map<String, Double> numbers = new HashMap<>();
    values
        .entrySet()
        .forEach(
            entry ->
                number(entry.getValue()).ifPresent(value -> numbers.put(entry.getKey(), value)));
    return Collections.unmodifiableMap(numbers);
  }

  private static Optional<Double> number(final JsonElement element) {
    if (!(element instanceof JsonPrimitive primitive)) {
      return Optional.empty();
    }
    if (primitive.isBoolean()) {
      return Optional.of(primitive.getAsBoolean() ? 1.0 : 0.0);
    }
    return primitive.isNumber() ? Optional.of(primitive.getAsDouble()) : Optional.empty();
  }
}
