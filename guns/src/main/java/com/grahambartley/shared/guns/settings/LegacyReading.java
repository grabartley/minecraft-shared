package com.grahambartley.shared.guns.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.guns.api.LegacySettings;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunSpec;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
    final JsonObject values = found.getAsJsonObject();
    GunOverrides overrides = into;
    for (final Map.Entry<String, List<LegacySettings.Target>> key : settings.keys().entrySet()) {
      final Optional<Double> value = number(values.get(key.getKey()));
      if (value.isEmpty()) {
        continue;
      }
      for (final LegacySettings.Target target : key.getValue()) {
        final Optional<GunSpec> spec = data.gun(target.gun());
        final double moved = target.stat().clamp(value.get() * target.scale());
        if (spec.isPresent() && spec.get().stats().get(target.stat()) != moved) {
          overrides = overrides.with(target.gun(), target.stat(), moved);
        }
      }
    }
    return overrides;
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
