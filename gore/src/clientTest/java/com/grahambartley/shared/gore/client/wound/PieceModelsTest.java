package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.PieceScale;
import java.util.Optional;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceModelsTest {

  private static final ChildScale BABY_BIPED = ChildScale.of(true, 2.0F, 2.0F, 24.0F);

  @ParameterizedTest(name = "rigged {0}, vanilla model {1}")
  @CsvSource({"true, true, RIG", "true, false, RIG", "false, true, VANILLA", "false, false, NONE"})
  @DisplayName("a rigged body throws a piece of its rig, else a vanilla model throws its own")
  void of(final boolean rigged, final boolean vanillaModel, final PieceModels.Source source) {
    assertEquals(source, PieceModels.Source.of(rigged, vanillaModel));
  }

  @Test
  @DisplayName("a vanilla piece takes the renderer's width and height and the body's own size")
  void vanilla() {
    assertEquals(
        new PieceScale(1.0625F * 2.0F, 1.0625F * 2.0F),
        PieceModels.vanillaScale(
            new Vector3f(1.0625F, 1.0625F, 1.0625F), 2.0F, Optional.empty(), BodyPart.LEFT_ARM));
    assertEquals(
        new PieceScale(0.5F, 0.75F),
        PieceModels.vanillaScale(
            new Vector3f(0.5F, 0.75F, 1.0F), 1.0F, Optional.empty(), BodyPart.HEAD));
  }

  @Test
  @DisplayName("a baby biped's arm or leg is thrown at half size and its head at three quarters")
  void babyBiped() {
    final Vector3f drawn = new Vector3f(1.0F, 1.0F, 1.0F);
    assertEquals(
        new PieceScale(0.5F, 0.5F),
        PieceModels.vanillaScale(drawn, 1.0F, Optional.of(BABY_BIPED), BodyPart.RIGHT_LEG));
    assertEquals(
        new PieceScale(0.75F, 0.75F),
        PieceModels.vanillaScale(drawn, 1.0F, Optional.of(BABY_BIPED), BodyPart.HEAD));
  }
}
