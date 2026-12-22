package com.grahambartley.shared.guns.api;

import java.util.List;
import java.util.Map;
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
}
