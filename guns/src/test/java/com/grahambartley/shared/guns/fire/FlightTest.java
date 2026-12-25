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
import net.minecraft.util.math.Vec3d;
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

  @ParameterizedTest(name = "from {0} to {1}: {2}")
  @CsvSource({
    "0, 8, 8",
    "24, 31, 31",
    "24, 32, 32",
    "24, 40, 32",
    "31, 90, 32",
    "32, 40, 32",
    "33, 40, 33"
  })
  @DisplayName("a stretch of flight ends where the ball is spent")
  void reach(final double from, final double to, final double end) {
    final Vec3d origin = new Vec3d(5, 60, -3);
    assertEquals(
        end,
        PISTOL.reach(origin, origin.add(from, 0, 0), origin.add(to, 0, 0)).x - origin.x,
        1.0E-9);
  }

  @Test
  @DisplayName("a falling ball is spent at its range from where it was fired")
  void reachWhileFalling() {
    final Vec3d end = PISTOL.reach(Vec3d.ZERO, new Vec3d(0, 0, 24), new Vec3d(0, -6, 40));
    assertEquals(32.0, end.length(), 1.0E-9);
    assertEquals(-6.0 / 16.0, end.y / (end.z - 24.0), 1.0E-9);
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

  @ParameterizedTest(name = "{0} damage, {1} blocks passed: {2}")
  @CsvSource({
    "9, 0, 9",
    "9, 1, 7.2",
    "9, 2, 5.76",
    "10, 0, 10",
    "10, 1, 8",
    "10, 2, 6.4",
    "10, -1, 10"
  })
  @DisplayName("a ball loses the gun's penetration loss through each block it passes")
  void throughBlocks(final double damage, final int passed, final double left) {
    assertEquals(left, PISTOL.throughBlocks(damage, passed), 1.0E-9);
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
  @DisplayName("a gun that pierces shields says so in its flight")
  void piercesShields() {
    final Flight piercing =
        Flight.of(new GunStats(Map.of(GunStat.PIERCES_SHIELDS, 1.0)), GunEffects.NONE);
    assertTrue(piercing.piercesShields());
    assertFalse(PISTOL.piercesShields());
  }

  private static Flight flight(
      final double unarmoured,
      final double armoured,
      final double armourShare,
      final double penetrationLoss) {
    return new Flight(
        10,
        16,
        0,
        32,
        0.01,
        unarmoured,
        armoured,
        armourShare,
        1,
        1,
        false,
        2,
        penetrationLoss,
        GunEffects.NONE);
  }

  @ParameterizedTest(name = "loss {0}: {1}")
  @CsvSource({"0, 10", "1, 0", "2, 0", "-1, 10"})
  @DisplayName("the loss is kept between nothing and everything")
  void clampedLoss(final double loss, final double left) {
    assertEquals(left, flight(1, 1, 1, loss).throughBlocks(10.0, 1), 1.0E-9);
  }

  @ParameterizedTest(name = "{0} damage, armoured {1}: {4}")
  @CsvSource({
    "10, false, 1.0, 0.5, 10.0",
    "10, true, 1.0, 0.5, 5.0",
    "10, false, 0.8, 1.2, 8.0",
    "10, true, 0.8, 1.2, 12.0"
  })
  @DisplayName("a round deals its unarmoured or armoured share by what the target wears")
  void onArmour(
      final double damage,
      final boolean worn,
      final double unarmoured,
      final double armoured,
      final double dealt) {
    assertEquals(dealt, flight(unarmoured, armoured, 1, 0).onArmour(damage, worn), 1.0E-9);
  }

  @ParameterizedTest(name = "armour share {0}: change {1}")
  @CsvSource({"0.25, -0.75", "0.5, -0.5", "0, -1", "-0.5, -1", "0.99, -0.01"})
  @DisplayName("a piercing round scales the target's armour down to its share for the hit")
  void armourChange(final double share, final double change) {
    assertEquals(change, flight(1, 1, share, 0).armourChange().orElseThrow(), 1.0E-9);
  }

  @ParameterizedTest(name = "armour share {0}")
  @CsvSource({"1", "1.5"})
  @DisplayName("a round that counts all of the armour leaves it alone")
  void fullShare(final double share) {
    assertEquals(Optional.empty(), flight(1, 1, share, 0).armourChange());
  }
}
