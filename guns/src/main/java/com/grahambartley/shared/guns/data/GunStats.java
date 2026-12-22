package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class GunStats {

  public static final Codec<GunStat> STAT_CODEC =
      Codec.STRING.comapFlatMap(
          key ->
              GunStat.byKey(key)
                  .map(DataResult::success)
                  .orElseGet(() -> DataResult.error(() -> "Unknown gun stat " + key)),
          GunStat::key);

  public static final GunStats DEFAULTS = new GunStats(Map.of());

  public static final Codec<GunStats> CODEC =
      statMap(Codec.DOUBLE).xmap(GunStats::new, GunStats::explicit);

  public static <V> Codec<Map<GunStat, V>> statMap(final Codec<V> values) {
    return Codec.unboundedMap(Codec.STRING, values).comapFlatMap(GunStats::byStat, GunStats::byKey);
  }

  static <V> DataResult<Map<GunStat, V>> byStat(final Map<String, V> named) {
    final EnumMap<GunStat, V> stats = new EnumMap<>(GunStat.class);
    final Map<String, V> renamed = new TreeMap<>();
    for (final Map.Entry<String, V> entry : named.entrySet()) {
      final Optional<GunStat> stat = GunStat.byKey(entry.getKey());
      if (stat.isPresent()) {
        stats.put(stat.get(), entry.getValue());
      } else if (!GunStat.renamedTo(entry.getKey()).isEmpty()) {
        renamed.put(entry.getKey(), entry.getValue());
      } else {
        return DataResult.error(() -> "Unknown gun stat " + entry.getKey());
      }
    }
    renamed.forEach(
        (key, value) -> GunStat.renamedTo(key).forEach(stat -> stats.putIfAbsent(stat, value)));
    return DataResult.success(stats);
  }

  private static <V> Map<String, V> byKey(final Map<GunStat, V> stats) {
    final Map<String, V> named = new TreeMap<>();
    stats.forEach((stat, value) -> named.put(stat.key(), value));
    return named;
  }

  private final EnumMap<GunStat, Double> values = new EnumMap<>(GunStat.class);

  public GunStats(final Map<GunStat, Double> values) {
    values.forEach((stat, value) -> this.values.put(stat, stat.clamp(value)));
  }

  public double get(final GunStat stat) {
    return values.getOrDefault(stat, stat.defaultValue());
  }

  public int integer(final GunStat stat) {
    return (int) Math.round(get(stat));
  }

  public boolean flag(final GunStat stat) {
    return get(stat) >= 0.5;
  }

  public Map<GunStat, Double> explicit() {
    return Map.copyOf(values);
  }

  public GunStats with(final GunStat stat, final double value) {
    final EnumMap<GunStat, Double> next = new EnumMap<>(values);
    next.put(stat, value);
    return new GunStats(next);
  }

  public GunStats apply(final List<StatChanges> sources) {
    final EnumMap<GunStat, Double> next = new EnumMap<>(GunStat.class);
    for (final GunStat stat : GunStat.values()) {
      next.put(stat, changed(stat, get(stat), sources));
    }
    return new GunStats(next);
  }

  private static double changed(
      final GunStat stat, final double base, final List<StatChanges> sources) {
    double value = base;
    for (final StatChange.Op op : StatChange.Op.values()) {
      for (final StatChanges source : sources) {
        final StatChange change = source.changes().get(stat);
        if (change != null && change.op() == op) {
          value =
              switch (op) {
                case SET -> change.value();
                case MULTIPLY -> value * change.value();
                case ADD -> value + change.value();
              };
        }
      }
    }
    return value;
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof GunStats stats && values.equals(stats.values);
  }

  @Override
  public int hashCode() {
    return values.hashCode();
  }

  @Override
  public String toString() {
    return "GunStats" + values;
  }
}
