package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatChangesTest {

  @Test
  @DisplayName("changes read from json keyed by stat")
  void reads() {
    final StatChanges changes =
        StatChanges.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"cone\": {\"multiply\": 2}, \"damage\": {\"add\": 1}}"))
            .getOrThrow();
    assertEquals(
        Map.of(GunStat.CONE, StatChange.multiply(2), GunStat.DAMAGE, StatChange.add(1)),
        changes.changes());
  }

  @Test
  @DisplayName("a change to the old steady spread changes the aimed and hip spread")
  void renamedKey() {
    assertEquals(
        Map.of(
            GunStat.AIMED_SPREAD,
            StatChange.multiply(0.5),
            GunStat.HIP_SPREAD,
            StatChange.multiply(0.5)),
        StatChanges.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"steady_spread\": {\"multiply\": 0.5}}"))
            .getOrThrow()
            .changes());
  }

  @Test
  @DisplayName("no changes is empty, and one change is not")
  void empty() {
    assertTrue(StatChanges.NONE.isEmpty());
    assertFalse(StatChanges.of(GunStat.CONE, StatChange.set(1)).isEmpty());
  }

  @Test
  @DisplayName("sets happen first, then multiplies, then adds, whatever order the sources come in")
  void applyOrder() {
    final GunStats base = new GunStats(Map.of(GunStat.DAMAGE, 10.0));
    final StatChanges add = StatChanges.of(GunStat.DAMAGE, StatChange.add(2));
    final StatChanges multiply = StatChanges.of(GunStat.DAMAGE, StatChange.multiply(1.5));
    final StatChanges set = StatChanges.of(GunStat.DAMAGE, StatChange.set(4));
    assertEquals(
        8.0, StatChanges.apply(base, List.of(add, multiply, set)).get(GunStat.DAMAGE), 1.0E-9);
    assertEquals(
        8.0, StatChanges.apply(base, List.of(set, add, multiply)).get(GunStat.DAMAGE), 1.0E-9);
  }

  @Test
  @DisplayName("several changes of one kind stack, and other stats are left alone")
  void stacks() {
    final GunStats base = new GunStats(Map.of(GunStat.CONE, 6.0, GunStat.DAMAGE, 9.0));
    final GunStats changed =
        StatChanges.apply(
            base,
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
        StatChanges.apply(
            GunStats.DEFAULTS, List.of(StatChanges.of(GunStat.FLASH, StatChange.add(5))));
    assertEquals(1.0, changed.get(GunStat.FLASH));
  }

  @Test
  @DisplayName("closer changes replace a stat's change and leave the other stats alone")
  void overridden() {
    final StatChanges general =
        new StatChanges(
            Map.of(GunStat.DAMAGE, StatChange.multiply(0.95), GunStat.HEARD_AT, StatChange.set(8)));
    assertEquals(
        Map.of(GunStat.DAMAGE, StatChange.multiply(0.95), GunStat.HEARD_AT, StatChange.set(12)),
        general.overriddenBy(StatChanges.of(GunStat.HEARD_AT, StatChange.set(12))).changes());
  }
}
