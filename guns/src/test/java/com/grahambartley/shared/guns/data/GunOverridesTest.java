package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.api.GunStat;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunOverridesTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");
  private static final Identifier MUSKET = Identifier.of("test", "musket");

  @Test
  @DisplayName("an override of the old steady spread overrides the aimed and hip spread")
  void renamedKey() {
    assertEquals(
        Map.of(PISTOL, Map.of(GunStat.AIMED_SPREAD, 2.0, GunStat.HIP_SPREAD, 2.0)),
        GunOverrides.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"test:pistol\": {\"steady_spread\": 2}}"))
            .getOrThrow()
            .guns());
  }

  @Test
  @DisplayName("overrides read from json by gun and stat")
  void reads() {
    final GunOverrides overrides =
        GunOverrides.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"test:pistol\": {\"damage\": 12, \"pellets\": 500}}"))
            .getOrThrow();
    assertEquals(
        Map.of(PISTOL, Map.of(GunStat.DAMAGE, 12.0, GunStat.PELLETS, 64.0)), overrides.guns());
  }

  @Test
  @DisplayName("with adds a value and without takes it away again")
  void withAndWithout() {
    final GunOverrides overrides =
        GunOverrides.NONE
            .with(PISTOL, GunStat.DAMAGE, 12)
            .with(PISTOL, GunStat.SPEED, 8)
            .with(MUSKET, GunStat.CONE, 10);
    assertEquals(
        Map.of(
            PISTOL, Map.of(GunStat.DAMAGE, 12.0, GunStat.SPEED, 8.0),
            MUSKET, Map.of(GunStat.CONE, 10.0)),
        overrides.guns());
    assertEquals(
        Map.of(PISTOL, Map.of(GunStat.SPEED, 8.0), MUSKET, Map.of(GunStat.CONE, 10.0)),
        overrides.without(PISTOL, GunStat.DAMAGE).guns());
    assertEquals(Map.of(MUSKET, Map.of(GunStat.CONE, 10.0)), overrides.without(PISTOL).guns());
  }

  @Test
  @DisplayName("a gun left with no values is dropped")
  void dropsEmpty() {
    assertEquals(
        GunOverrides.NONE,
        GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12).without(PISTOL, GunStat.DAMAGE));
  }

  @Test
  @DisplayName("overrides write out and read back the same")
  void roundTrip() {
    final GunOverrides overrides = GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12);
    assertEquals(
        overrides,
        GunOverrides.CODEC
            .parse(
                JsonOps.INSTANCE,
                GunOverrides.CODEC.encodeStart(JsonOps.INSTANCE, overrides).getOrThrow())
            .getOrThrow());
  }
}
