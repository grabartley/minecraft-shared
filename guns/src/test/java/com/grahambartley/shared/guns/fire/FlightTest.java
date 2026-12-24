package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunEffects;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FlightTest {

  private static final GunEffects RUBBER =
      new GunEffects(
          true,
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty());

  private static final Flight PISTOL =
      Flight.of(
          new GunStats(
              Map.of(
                  GunStat.DAMAGE, 9.0,
                  GunStat.TRUE_RANGE, 16.0,
                  GunStat.SPENT_RANGE, 32.0,
                  GunStat.GRAVITY, 0.01,
                  GunStat.ARMOUR_SHARE, 0.5)),
          RUBBER);

  @Test
  @DisplayName("a flight keeps the gun's numbers from the moment it fired")
  void of() {
    assertEquals(new Flight(9, 16, 0, 32, 0.01, 1, 1, 0.5, 1, 1, false, 2, 0.2, RUBBER), PISTOL);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"0, 9", "16, 9", "24, 4.5", "28, 2.25", "32, 0", "50, 0"})
  @DisplayName("a ball hits full to its true range and falls to nothing when spent")
  void blow(final double travelled, final double damage) {
    assertEquals(damage, PISTOL.blow(travelled), 1.0E-9);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"31.9, false", "32, true", "40, true"})
  @DisplayName("a ball is spent at the gun's spent range")
  void spent(final double travelled, final boolean spent) {
    assertEquals(spent, PISTOL.spent(travelled));
  }

  @Test
  @DisplayName("a flight saves and loads the same")
  void roundTrip() {
    assertEquals(
        PISTOL,
        Flight.CODEC
            .parse(
                JsonOps.INSTANCE, Flight.CODEC.encodeStart(JsonOps.INSTANCE, PISTOL).getOrThrow())
            .getOrThrow());
  }

  @ParameterizedTest(name = "head {0}, head damage {1}: {2}")
  @CsvSource({"false, 1.5, 6", "true, 1.5, 9", "true, 2, 12", "true, 1, 6", "false, 2, 6"})
  @DisplayName("a blow on the head is multiplied by the gun's head damage")
  void onPart(final boolean head, final double headDamage, final double dealt) {
    final Flight flight =
        Flight.of(new GunStats(Map.of(GunStat.HEAD_DAMAGE, headDamage)), GunEffects.NONE);
    assertEquals(dealt, flight.onPart(6.0, head), 1.0E-9);
  }

  @Test
  @DisplayName("a bullet saved before head damage existed loads with no head bonus")
  void olderSave() {
    final JsonObject json =
        Flight.CODEC.encodeStart(JsonOps.INSTANCE, PISTOL).getOrThrow().getAsJsonObject();
    json.remove("head_damage");
    assertEquals(1.0, Flight.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().headDamage());
  }

  @ParameterizedTest(name = "{0} blocks passed: {1}")
  @CsvSource({"0, 9", "1, 7.2", "2, 5.76"})
  @DisplayName("a ball loses the gun's penetration loss through each block it passes")
  void throughBlocks(final int passed, final double left) {
    assertEquals(left, PISTOL.throughBlocks(9.0, passed), 1.0E-9);
  }

  @Test
  @DisplayName("a bullet saved before penetration existed loads with the default penetration")
  void olderSaveWithoutPenetration() {
    final JsonObject json =
        Flight.CODEC.encodeStart(JsonOps.INSTANCE, PISTOL).getOrThrow().getAsJsonObject();
    json.remove("penetration");
    json.remove("penetration_loss");
    final Flight loaded = Flight.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    assertEquals(2, loaded.penetration());
    assertEquals(0.2, loaded.penetrationLoss(), 1.0E-9);
  }

  @Test
  @DisplayName("a bullet saved before effects existed loads with none")
  void olderSaveWithoutEffects() {
    final JsonObject json =
        Flight.CODEC.encodeStart(JsonOps.INSTANCE, PISTOL).getOrThrow().getAsJsonObject();
    json.remove("effects");
    assertEquals(
        GunEffects.NONE, Flight.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().effects());
  }

  @Test
  @DisplayName("a flight with no gun behind it uses the default stats")
  void none() {
    assertEquals(Flight.of(GunStats.DEFAULTS, GunEffects.NONE), Flight.NONE);
  }

  @Test
  @DisplayName("a gun that pierces shields says so in its flight")
  void piercesShields() {
    final Flight piercing =
        Flight.of(new GunStats(Map.of(GunStat.PIERCES_SHIELDS, 1.0)), GunEffects.NONE);
    assertTrue(piercing.piercesShields());
    assertFalse(PISTOL.piercesShields());
  }
}
