package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record StatChanges(Map<GunStat, StatChange> changes) {

  public static final StatChanges NONE = new StatChanges(Map.of());

  public static final Codec<StatChanges> CODEC =
      GunStats.statMap(StatChange.CODEC).xmap(StatChanges::new, StatChanges::changes);

  public StatChanges {
    final EnumMap<GunStat, StatChange> copy = new EnumMap<>(GunStat.class);
    copy.putAll(changes);
    changes = Map.copyOf(copy);
  }

  public static StatChanges of(final GunStat stat, final StatChange change) {
    return new StatChanges(Map.of(stat, change));
  }

  public static GunStats apply(final GunStats base, final List<StatChanges> sources) {
    final EnumMap<GunStat, Double> next = new EnumMap<>(GunStat.class);
    for (final GunStat stat : GunStat.values()) {
      next.put(stat, changed(stat, base.get(stat), sources));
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

  public StatChanges overriddenBy(final StatChanges closer) {
    final EnumMap<GunStat, StatChange> merged = new EnumMap<>(GunStat.class);
    merged.putAll(changes);
    merged.putAll(closer.changes);
    return new StatChanges(merged);
  }

  public boolean isEmpty() {
    return changes.isEmpty();
  }
}
