package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.util.Identifier;

public record GunOverrides(Map<Identifier, Map<GunStat, Double>> guns) {

  public static final GunOverrides NONE = new GunOverrides(Map.of());

  public static final Codec<GunOverrides> CODEC =
      Codec.unboundedMap(Identifier.CODEC, GunStats.statMap(Codec.DOUBLE))
          .xmap(GunOverrides::new, GunOverrides::guns);

  public GunOverrides {
    final TreeMap<Identifier, Map<GunStat, Double>> copy = new TreeMap<>();
    guns.forEach(
        (id, values) -> {
          if (!values.isEmpty()) {
            final EnumMap<GunStat, Double> clamped = new EnumMap<>(GunStat.class);
            values.forEach((stat, value) -> clamped.put(stat, stat.clamp(value)));
            copy.put(id, Collections.unmodifiableMap(clamped));
          }
        });
    guns = Collections.unmodifiableMap(copy);
  }

  public GunOverrides with(final Identifier gun, final GunStat stat, final double value) {
    final Map<Identifier, Map<GunStat, Double>> next = new TreeMap<>(guns);
    final EnumMap<GunStat, Double> values = new EnumMap<>(GunStat.class);
    values.putAll(guns.getOrDefault(gun, Map.of()));
    values.put(stat, value);
    next.put(gun, values);
    return new GunOverrides(next);
  }

  public GunOverrides without(final Identifier gun, final GunStat stat) {
    final Map<Identifier, Map<GunStat, Double>> next = new TreeMap<>(guns);
    final EnumMap<GunStat, Double> values = new EnumMap<>(GunStat.class);
    values.putAll(guns.getOrDefault(gun, Map.of()));
    values.remove(stat);
    next.put(gun, values);
    return new GunOverrides(next);
  }

  public GunOverrides without(final Identifier gun) {
    final Map<Identifier, Map<GunStat, Double>> next = new TreeMap<>(guns);
    next.remove(gun);
    return new GunOverrides(next);
  }
}
