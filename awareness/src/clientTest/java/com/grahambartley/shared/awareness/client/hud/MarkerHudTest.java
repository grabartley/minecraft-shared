package com.grahambartley.shared.awareness.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessState;
import java.util.Optional;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MarkerHudTest {

  private static final Matrix4f PROJECTION =
      new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0F / 9.0F, 0.05F, 100.0F);
  private static final Matrix4f VIEW = new Matrix4f();

  private static Optional<Vector2f> project(final float x, final float y, final float z) {
    return MarkerHud.project(PROJECTION, VIEW, new Vector3f(x, y, z), 480.0F, 270.0F);
  }

  @Test
  void aPointStraightAheadIsInTheMiddle() {
    final Vector2f at = project(0.0F, 0.0F, -10.0F).orElseThrow();
    assertEquals(240.0F, at.x, 1.0e-3F);
    assertEquals(135.0F, at.y, 1.0e-3F);
  }

  @Test
  void rightIsRightAndUpIsUp() {
    final Vector2f at = project(2.0F, 2.0F, -10.0F).orElseThrow();
    assertTrue(at.x > 240.0F);
    assertTrue(at.y < 135.0F);
  }

  @Test
  void aPointBehindTheCameraIsNotPlaced() {
    assertEquals(Optional.empty(), project(0.0F, 0.0F, 10.0F));
  }

  @Test
  void theViewTurnsThePointFirst() {
    final Matrix4f turned = new Matrix4f().rotateY((float) Math.toRadians(90.0));
    final Vector2f at =
        MarkerHud.project(PROJECTION, turned, new Vector3f(10.0F, 0.0F, 0.0F), 480.0F, 270.0F)
            .orElseThrow();
    assertEquals(240.0F, at.x, 1.0e-3F);
  }

  @ParameterizedTest
  @CsvSource({"CALM, NONE", "SUSPICIOUS, DIAMOND", "SEARCHING, QUESTION", "ALERTED, EXCLAMATION"})
  void eachStateHasItsShape(final AwarenessState state, final MarkerHud.Shape shape) {
    assertEquals(shape, MarkerHud.Shape.of(state));
  }
}
