package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Optional;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceScaleTest {

  private static final ChildScale BABY_BIPED = ChildScale.of(true, 2.0F, 2.0F, 24.0F);

  @ParameterizedTest(name = "({0}, {1}) times {2}")
  @CsvSource({"1, 1, 0.9375", "0.9, 1.1, 2", "1.2, 0.8, 0"})
  @DisplayName("a body's own size scales both of a piece's draw scales alike")
  void times(final float width, final float height, final float by) {
    assertEquals(new PieceScale(width * by, height * by), new PieceScale(width, height).times(by));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"0.9375", "1.5"})
  @DisplayName("a uniform scale is the same across and up")
  void uniform(final float scale) {
    assertEquals(new PieceScale(scale, scale), PieceScale.uniform(scale));
  }

  @Test
  @DisplayName("a vanilla piece takes the renderer's width and height and the body's own size")
  void vanilla() {
    assertEquals(
        new PieceScale(1.0625F * 2.0F, 1.0625F * 2.0F),
        PieceScale.vanilla(
            new Vector3f(1.0625F, 1.0625F, 1.0625F), 2.0F, Optional.empty(), BodyPart.LEFT_ARM));
    assertEquals(
        new PieceScale(0.5F, 0.75F),
        PieceScale.vanilla(new Vector3f(0.5F, 0.75F, 1.0F), 1.0F, Optional.empty(), BodyPart.HEAD));
  }

  @Test
  @DisplayName("a baby biped's arm or leg is thrown at half size and its head at three quarters")
  void babyBiped() {
    final Vector3f drawn = new Vector3f(1.0F, 1.0F, 1.0F);
    assertEquals(
        new PieceScale(0.5F, 0.5F),
        PieceScale.vanilla(drawn, 1.0F, Optional.of(BABY_BIPED), BodyPart.RIGHT_LEG));
    assertEquals(
        new PieceScale(0.75F, 0.75F),
        PieceScale.vanilla(drawn, 1.0F, Optional.of(BABY_BIPED), BodyPart.HEAD));
  }
}
