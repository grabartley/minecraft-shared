package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;

public record StatChanges(Map<GunStat, StatChange> changes) {

  public static final StatChanges NONE = new StatChanges(Map.of());

  public static final Codec<StatChanges> CODEC =
      Codec.unboundedMap(GunStats.STAT_CODEC, StatChange.CODEC)
          .xmap(StatChanges::new, StatChanges::changes);

  public StatChanges {
    final EnumMap<GunStat, StatChange> copy = new EnumMap<>(GunStat.class);
    copy.putAll(changes);
    changes = Map.copyOf(copy);
  }

  public static StatChanges of(final GunStat stat, final StatChange change) {
    return new StatChanges(Map.of(stat, change));
  }

  public boolean isEmpty() {
    return changes.isEmpty();
  }
}
