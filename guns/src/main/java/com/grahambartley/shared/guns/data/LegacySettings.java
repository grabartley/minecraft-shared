package com.grahambartley.shared.guns.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record LegacySettings(String file, String section, Map<String, List<Target>> keys) {

  public record Target(Identifier gun, GunStat stat, double scale) {

    public static Target of(final Identifier gun, final GunStat stat) {
      return new Target(gun, stat, 1.0);
    }
  }

  public LegacySettings {
    keys = Map.copyOf(keys);
  }

  public GunOverrides read(final JsonObject root, final GunData data, final GunOverrides into) {
    final JsonElement found = root.get(section);
    if (found == null || !found.isJsonObject()) {
      return into;
    }
    final JsonObject values = found.getAsJsonObject();
    GunOverrides overrides = into;
    for (final Map.Entry<String, List<Target>> key : keys.entrySet()) {
      final Optional<Double> value = number(values.get(key.getKey()));
      if (value.isEmpty()) {
        continue;
      }
      for (final Target target : key.getValue()) {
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
