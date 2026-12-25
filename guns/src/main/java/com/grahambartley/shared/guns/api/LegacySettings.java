package com.grahambartley.shared.guns.api;

import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.util.Identifier;

public record LegacySettings(
    String file, String section, Map<String, List<Target>> keys, List<Computed> computed) {

  public record Target(Identifier gun, GunStat stat, double scale) {

    public static Target of(final Identifier gun, final GunStat stat) {
      return new Target(gun, stat, 1.0);
    }
  }

  public record Computed(
      Identifier gun, GunStat stat, ToDoubleFunction<Map<String, Double>> value) {}

  public LegacySettings {
    keys = Map.copyOf(keys);
    computed = List.copyOf(computed);
  }

  public LegacySettings(
      final String file, final String section, final Map<String, List<Target>> keys) {
    this(file, section, keys, List.of());
  }
}
