package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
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
}
