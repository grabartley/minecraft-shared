package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunStatsTest {

  @Test
  @DisplayName("a stat that is not set reads its default")
  void defaults() {
    for (final GunStat stat : GunStat.values()) {
      assertEquals(stat.defaultValue(), GunStats.DEFAULTS.get(stat));
    }
  }

  @Test
  @DisplayName("set values are clamped to their limits")
  void clamped() {
    final GunStats stats = new GunStats(Map.of(GunStat.PELLETS, 500.0, GunStat.DAMAGE, -1.0));
    assertEquals(64.0, stats.get(GunStat.PELLETS));
    assertEquals(0.0, stats.get(GunStat.DAMAGE));
  }

  @ParameterizedTest(name = "{0}: integer {1}, flag {2}")
  @CsvSource({"0.4, 0, false", "0.5, 1, true", "0.6, 1, true", "1, 1, true", "0, 0, false"})
  @DisplayName("whole numbers round, and a flag is on from a half")
  void integerAndFlag(final double value, final int integer, final boolean flag) {
    final GunStats stats = new GunStats(Map.of(GunStat.FLASH, value));
    assertEquals(integer, stats.integer(GunStat.FLASH));
    assertEquals(flag, stats.flag(GunStat.FLASH));
  }

  @Test
  @DisplayName("sets happen first, then multiplies, then adds, whatever order the sources come in")
  void applyOrder() {
    final GunStats base = new GunStats(Map.of(GunStat.DAMAGE, 10.0));
    final StatChanges add = StatChanges.of(GunStat.DAMAGE, StatChange.add(2));
    final StatChanges multiply = StatChanges.of(GunStat.DAMAGE, StatChange.multiply(1.5));
    final StatChanges set = StatChanges.of(GunStat.DAMAGE, StatChange.set(4));
    assertEquals(8.0, base.apply(List.of(add, multiply, set)).get(GunStat.DAMAGE), 1.0E-9);
    assertEquals(8.0, base.apply(List.of(set, add, multiply)).get(GunStat.DAMAGE), 1.0E-9);
  }

  @Test
  @DisplayName("several changes of one kind stack, and other stats are left alone")
  void stacks() {
    final GunStats base = new GunStats(Map.of(GunStat.CONE, 6.0, GunStat.DAMAGE, 9.0));
    final GunStats changed =
        base.apply(
            List.of(
                StatChanges.of(GunStat.CONE, StatChange.multiply(2)),
                StatChanges.of(GunStat.CONE, StatChange.multiply(1.5)),
                StatChanges.of(GunStat.CONE, StatChange.add(1))));
    assertEquals(19.0, changed.get(GunStat.CONE), 1.0E-9);
    assertEquals(9.0, changed.get(GunStat.DAMAGE), 1.0E-9);
  }

  @Test
  @DisplayName("a change that goes past a stat's limits is clamped")
  void applyClamps() {
    final GunStats changed =
        GunStats.DEFAULTS.apply(List.of(StatChanges.of(GunStat.FLASH, StatChange.add(5))));
    assertEquals(1.0, changed.get(GunStat.FLASH));
  }

  @Test
  @DisplayName("with changes one stat and keeps the rest")
  void with() {
    final GunStats stats = new GunStats(Map.of(GunStat.DAMAGE, 9.0)).with(GunStat.SPEED, 8.0);
    assertEquals(Map.of(GunStat.DAMAGE, 9.0, GunStat.SPEED, 8.0), stats.explicit());
  }

  @Test
  @DisplayName("stats read from and write to json by key")
  void codec() {
    final GunStats stats =
        GunStats.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"damage\": 9, \"speed\": 8}"))
            .getOrThrow();
    assertEquals(new GunStats(Map.of(GunStat.DAMAGE, 9.0, GunStat.SPEED, 8.0)), stats);
    assertEquals(
        stats,
        GunStats.CODEC
            .parse(
                JsonOps.INSTANCE, GunStats.CODEC.encodeStart(JsonOps.INSTANCE, stats).getOrThrow())
            .getOrThrow());
  }

  @Test
  @DisplayName("an old steady spread fills both the aimed and hip spread, and a new key beats it")
  void renamedKey() {
    assertEquals(
        new GunStats(Map.of(GunStat.AIMED_SPREAD, 1.5, GunStat.HIP_SPREAD, 1.5)),
        GunStats.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"steady_spread\": 1.5}"))
            .getOrThrow());
    assertEquals(
        new GunStats(Map.of(GunStat.AIMED_SPREAD, 1.5, GunStat.HIP_SPREAD, 4.0)),
        GunStats.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"hip_spread\": 4, \"steady_spread\": 1.5}"))
            .getOrThrow());
  }

  @Test
  @DisplayName("an unknown stat key is an error")
  void unknownKey() {
    assertTrue(
        GunStats.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"bayonet\": 1}"))
            .error()
            .isPresent());
  }

  @Test
  @DisplayName("stats are equal by value")
  void equality() {
    assertEquals(
        new GunStats(Map.of(GunStat.DAMAGE, 9.0)).hashCode(),
        new GunStats(Map.of(GunStat.DAMAGE, 9.0)).hashCode());
    assertFalse(new GunStats(Map.of(GunStat.DAMAGE, 9.0)).equals(GunStats.DEFAULTS));
    assertTrue(GunStats.DEFAULTS.toString().startsWith("GunStats"));
  }
}
