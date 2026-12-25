package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HitZoneTest {

  private static final Box BODY = new Box(-0.3, 0.0, -0.3, 0.3, 2.0, 0.3);

  @ParameterizedTest(name = "a shot level at height {0} lands at {0}")
  @CsvSource({"0.2", "1.0", "1.6", "1.95"})
  @DisplayName("a level shot lands at the height it flew, not at the feet")
  void impactHeight(final double height) {
    final Vec3d at = HitZone.impact(BODY, new Vec3d(-5, height, 0), new Vec3d(5, height, 0));
    assertEquals(height, at.y, 1.0E-9);
    assertEquals(-0.3, at.x, 1.0E-9);
  }

  @Test
  @DisplayName("a shot through the collision margin above the head lands on top of the body")
  void grazeAboveTheHead() {
    final Vec3d at = HitZone.impact(BODY, new Vec3d(-5, 2.2, 0), new Vec3d(5, 2.2, 0));
    assertEquals(2.0, at.y, 1.0E-9);
  }

  @ParameterizedTest(name = "a path at height {0}: head {1}")
  @CsvSource({"1.0, false", "1.49, false", "1.6, true", "1.95, true"})
  @DisplayName("a path through the body is a head shot where it enters the top quarter")
  void pathHead(final double height, final boolean head) {
    assertEquals(head, HitZone.head(BODY, new Vec3d(-5, height, 0), new Vec3d(5, height, 0)));
  }

  @ParameterizedTest(name = "a path that {0}")
  @CsvSource({
    "grazes the collision margin above the head, 2.2, 0",
    "passes beside the head, 1.9, 3"
  })
  @DisplayName("a path that never enters the body is not a head shot")
  void outsideIsNoHeadShot(final String path, final double height, final double side) {
    assertFalse(HitZone.head(BODY, new Vec3d(-5, height, side), new Vec3d(5, height, side)));
  }

  @Test
  @DisplayName("a shot from inside the body is judged where it starts")
  void fromInside() {
    assertTrue(HitZone.head(BODY, new Vec3d(0, 1.8, 0), new Vec3d(0, 1.8, 5)));
    assertFalse(HitZone.head(BODY, new Vec3d(0, 0.5, 0), new Vec3d(0, 0.5, 5)));
  }

  @Test
  @DisplayName("a shot that starts inside the body lands where its path is nearest the middle")
  void startsInside() {
    final Vec3d at = HitZone.impact(BODY, new Vec3d(0, 1.8, 0), new Vec3d(0, 1.8, 0));
    assertEquals(new Vec3d(0, 1.8, 0), at);
  }

  @ParameterizedTest(name = "height {0}: head {1}")
  @CsvSource({"0.0, false", "1.0, false", "1.49, false", "1.5, true", "1.9, true", "2.0, true"})
  @DisplayName("the top quarter of the body is the head")
  void head(final double height, final boolean head) {
    assertEquals(head, HitZone.head(BODY, new Vec3d(0, height, -0.3)));
  }

  @Test
  @DisplayName("a body with no height has no head")
  void flatBody() {
    assertFalse(HitZone.head(new Box(0, 1, 0, 1, 1, 1), new Vec3d(0.5, 1, 0.5)));
  }
}
