package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ChildScaleTest {

  private static final float CLOSE = 1.0e-6F;
  private static final ChildScale BIPED = ChildScale.of(true, 2.0F, 2.0F, 24.0F);

  @Test
  @DisplayName("a baby biped draws its head at three quarters and its body at half size")
  void biped() {
    assertEquals(0.75F, BIPED.of(BodyPart.HEAD), CLOSE);
    assertEquals(0.5F, BIPED.of(BodyPart.RIGHT_ARM), CLOSE);
    assertEquals(0.5F, BIPED.of(BodyPart.LEFT_LEG), CLOSE);
  }

  @Test
  @DisplayName("a model whose baby head is not scaled keeps its head at full size")
  void headNotScaled() {
    assertEquals(1.0F, ChildScale.of(false, 2.0F, 2.0F, 24.0F).of(BodyPart.HEAD), CLOSE);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("every part but the head takes the body's scale")
  void bodyParts(final BodyPart part) {
    final ChildScale scale = ChildScale.of(true, 3.0F, 4.0F, 0.0F);
    assertEquals(part == BodyPart.HEAD ? 0.5F : 0.25F, scale.of(part), CLOSE);
  }

  @Test
  @DisplayName("the body is shrunk and then dropped by its offset in pixels, as the model does")
  void toBody() {
    final MatrixStack stack = new MatrixStack();
    BIPED.toBody(stack);
    final Vector3f at = stack.peek().getPositionMatrix().transformPosition(new Vector3f(1, 1, 1));
    assertEquals(0.5F, at.x(), CLOSE);
    assertEquals(0.5F + 0.5F * 24.0F / 16.0F, at.y(), CLOSE);
    assertEquals(0.5F, at.z(), CLOSE);
  }
}
