package com.grahambartley.shared.gore.sever;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.bleed.WoundSite;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BlowAimTest {

  private static final Box BODY = new Box(-0.3, 0.0, -0.3, 0.3, 1.8, 0.3);

  @ParameterizedTest(name = "facing {0}, struck at x {1} y {2}: {3}")
  @CsvSource({
    "0, -0.25, 1.1, RIGHT_ARM",
    "0, 0.25, 1.1, LEFT_ARM",
    "0, 0.0, 1.1, ",
    "0, 0.0, 1.6, HEAD",
    "0, -0.1, 0.4, RIGHT_LEG",
    "0, 0.1, 0.4, LEFT_LEG",
    "180, -0.25, 1.1, LEFT_ARM",
    "180, 0.1, 0.4, RIGHT_LEG"
  })
  @DisplayName("a blow from the front lands on the part at that height and side")
  void fromFront(final float yaw, final double x, final double y, final BodyPart part) {
    final double front = yaw == 0.0F ? 2.0 : -2.0;
    assertEquals(
        Optional.ofNullable(part),
        BlowAim.part(
            BodyZones.DEFAULT, BODY, new Vec3d(x, y, front), new Vec3d(x, y, -front), yaw));
  }

  @ParameterizedTest(name = "yaw {0}, point x {1} z {2}: side {3}")
  @CsvSource({"0, -0.3, 0, 1", "0, 0.3, 0, -1", "90, 0, -0.3, 1", "90, 0, 0.3, -1", "0, 0, 0.3, 0"})
  @DisplayName("the side is measured across the body from the way it faces, right positive")
  void side(final float yaw, final double x, final double z, final double side) {
    assertEquals(side, BlowAim.side(BODY, new Vec3d(x, 1.0, z), yaw), 1.0E-9);
  }

  @ParameterizedTest(name = "y {0}: {1}")
  @CsvSource({"0.0, 0.0", "0.9, 0.5", "1.8, 1.0", "-1.0, 0.0", "3.0, 1.0"})
  @DisplayName("height is the share of the body below the point")
  void height(final double y, final double share) {
    assertEquals(share, BlowAim.height(BODY, new Vec3d(0.0, y, 0.0)), 1.0E-9);
  }

  @ParameterizedTest(name = "a line at y {0} that misses the body meets it at y {1}")
  @CsvSource({"1.1, 1.1", "2.5, 1.8", "-0.5, 0.0"})
  @DisplayName("a line that just misses the body still lands on its nearest point")
  void nearestWhenMissed(final double y, final double landed) {
    final Vec3d point = BlowAim.meet(BODY, new Vec3d(-2.0, y, 1.0), new Vec3d(2.0, y, 1.0));
    assertEquals(landed, point.y, 1.0E-9);
    assertEquals(0.3, point.z, 1.0E-9);
  }

  @ParameterizedTest(name = "at y {0} z {1}, moving y {2} z {3}: goes in at y {4}")
  @CsvSource({
    "1.7, -3.3, -0.5, 3.0, 1.2",
    "1.0, -0.8, 0.0, 1.0, 1.0",
    "0.9, 0.2, -0.5, 1.0, 1.15",
    "1.2, -0.3, 0.0, 0.0, 1.2"
  })
  @DisplayName("a shot goes in where its path meets the body, not at the height it was fired from")
  void impact(
      final double y, final double z, final double fall, final double speed, final double entry) {
    final LivingEntity victim = mock(LivingEntity.class);
    when(victim.getBoundingBox()).thenReturn(BODY);
    final Entity shot = mock(Entity.class);
    when(shot.getPos()).thenReturn(new Vec3d(0.0, y, z));
    when(shot.getVelocity()).thenReturn(new Vec3d(0.0, fall, speed));
    final Vec3d point = BlowAim.impact(victim, shot);
    assertEquals(entry, point.y, 1.0E-9);
    assertEquals(-0.3, point.z, 1.0E-9);
  }

  @ParameterizedTest(name = "blast {0}, direct {1}, projectile {2}, player {3}: {4}")
  @CsvSource({
    "false, true, false, true, LINE_OF_SIGHT",
    "false, true, false, false, MOB_WEIGHTS",
    "false, false, true, true, IMPACT",
    "false, false, true, false, IMPACT",
    "false, false, false, true, RANDOM_LIMB",
    "false, false, false, false, RANDOM_LIMB",
    "true, true, false, false, RANDOM_LIMB",
    "true, true, false, true, RANDOM_LIMB",
    "true, false, true, false, RANDOM_LIMB"
  })
  @DisplayName("players aim, mobs roll by weight, shots use the impact and blasts pick at random")
  void picks(
      final boolean blast,
      final boolean direct,
      final boolean projectile,
      final boolean player,
      final BlowAim.Aim aim) {
    assertEquals(aim, BlowAim.Aim.of(blast, direct, projectile, player));
  }

  @ParameterizedTest(name = "{0} facing {1}")
  @CsvSource({"HEAD, 0", "RIGHT_ARM, 0", "LEFT_ARM, 37", "RIGHT_LEG, 120", "LEFT_LEG, 300"})
  @DisplayName(
      "hit location reads each cut site, just past its joint line, as the part it belongs to")
  void readsBackAsThePart(final BodyPart part, final float yaw) {
    final BodyZones zones = new BodyZones(0.25, 0.375, 0.5, Map.of(BodyPart.HEAD, 1));
    final Vec3d site = WoundSite.offset(zones, part, 0.6, 1.8, yaw, true);
    final Vec3d nudged =
        switch (part) {
          case HEAD -> site.add(0.0, 0.01, 0.0);
          case RIGHT_LEG, LEFT_LEG -> site.add(0.0, -0.01, 0.0);
          default -> site;
        };
    assertEquals(
        part,
        zones.at(BlowAim.height(BODY, nudged), BlowAim.side(BODY, nudged, yaw)).orElseThrow());
  }
}
