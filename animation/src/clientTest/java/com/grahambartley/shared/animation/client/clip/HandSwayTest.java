package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import java.util.Set;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.animation.Animation;

class HandSwayTest {

  @ParameterizedTest
  @CsvSource({
    "80, 0, 0",
    "120, 0, 20",
    "0, 0, -40",
    "-60, 0, -45",
    "300, 0, 45",
  })
  @DisplayName("the hand turns half as far as the arm does past straight ahead, up to 45 degrees")
  void pitch(final double raise, final double flare, final double pitch) {
    final BonePose hand = HandSway.of(radians(raise, flare), 0.0F);
    assertEquals(pitch, Math.toDegrees(hand.angles().x), 1e-3);
  }

  @Test
  @DisplayName("an arm that reaches moves the hand forward along the way it points")
  void reach() {
    final BonePose hand = HandSway.of(radians(120.0, 30.0), -3.0F);
    final Vector3f expected =
        new Matrix4f()
            .rotate(RotationAxis.POSITIVE_X.rotationDegrees(20.0F))
            .rotate(RotationAxis.POSITIVE_Y.rotationDegrees(-15.0F))
            .translate(0.0F, 0.0F, -0.15F)
            .getTranslation(new Vector3f());
    final Vector3f moved =
        new Vector3f(-hand.position().x(), hand.position().y(), hand.position().z()).div(16.0F);
    assertTrue(moved.equals(expected, 1e-5F), () -> moved + " is not " + expected);
  }

  @Test
  @DisplayName("only arms that turn sway a hand")
  void bones() {
    final Animation clip =
        TestClips.clip(
            Animation.LoopType.PLAY_ONCE,
            TestClips.turned("body", 1.0, 0.0, 0.0),
            TestClips.turned("left_arm", 1.0, 0.0, 0.0));
    assertEquals(Set.of("left_hand"), HandSway.of(clip, 0.0F).keySet());
  }

  private static Vector3f radians(final double raise, final double flare) {
    return new Vector3f((float) Math.toRadians(raise), 0.0F, (float) Math.toRadians(flare));
  }
}
