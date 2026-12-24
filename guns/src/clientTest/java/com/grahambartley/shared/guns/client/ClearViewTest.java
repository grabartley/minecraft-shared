package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClearViewTest {

  private static final Matrix4f SQUARE_RIGHT_ANGLE_VIEW =
      new Matrix4f().perspective((float) Math.PI / 2.0F, 1.0F, 0.05F, 100.0F);

  private static boolean covers(final float x, final float y, final float z, final float half) {
    return ClearView.covers(
        SQUARE_RIGHT_ANGLE_VIEW, new Vector3f(x, y, z), new Quaternionf(), half);
  }

  @ParameterizedTest(name = "at {0}, {1}, half a width of {2}: {3}")
  @CsvSource({
    "0, 0, 0.1, true",
    "0.9, 0, 0.1, true",
    "1.2, 0, 0.1, false",
    "-1.2, 0, 0.1, false",
    "0, 1.2, 0.1, false",
    "0, -1.2, 0.1, false",
    "1.2, 0, 0.3, true",
    "0, -1.2, 0.3, true",
    "1.2, 1.2, 0.1, false",
    "0, 0, 5, true"
  })
  @DisplayName("3 blocks away in a view 6 wide, the middle 2 blocks each way are kept clear")
  void middleThird(final float x, final float y, final float half, final boolean covers) {
    assertEquals(covers, covers(x, y, -3.0F, half));
  }

  @Test
  @DisplayName("the same smoke farther off is nearer the middle")
  void distance() {
    assertEquals(false, covers(1.2F, 0.0F, -3.0F, 0.1F));
    assertEquals(true, covers(1.2F, 0.0F, -6.0F, 0.1F));
  }

  @Test
  @DisplayName("smoke that reaches behind the eye counts as in the way")
  void behindTheEye() {
    assertTrue(covers(5.0F, 0.0F, 0.0F, 0.1F));
  }

  @Test
  @DisplayName("smoke turned edge on takes up less of the view")
  void turned() {
    final Quaternionf edgeOn = new Quaternionf().rotateY((float) Math.PI / 2.0F);
    assertEquals(
        false,
        ClearView.covers(SQUARE_RIGHT_ANGLE_VIEW, new Vector3f(1.2F, 0.0F, -3.0F), edgeOn, 0.3F));
  }
}
