package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LimbFitTest {

  private static final float CLOSE = 1.0e-5F;

  private static final LimbMesh.Bounds FROM =
      new LimbMesh.Bounds(new Vector3f(-1.0F, 0.0F, 2.0F), new Vector3f(1.0F, 5.0F, 3.0F));
  private static final LimbMesh.Bounds TO =
      new LimbMesh.Bounds(new Vector3f(4.0F, -3.0F, -1.0F), new Vector3f(8.0F, 9.0F, 2.0F));

  private static void assertVector(final Vector3f expected, final Vector3f actual) {
    assertEquals(expected.x(), actual.x(), CLOSE, "x");
    assertEquals(expected.y(), actual.y(), CLOSE, "y");
    assertEquals(expected.z(), actual.z(), CLOSE, "z");
  }

  @Test
  @DisplayName("a fit lays the corners of one cross-section on the other and leaves height alone")
  void mapsCorners() {
    final LimbFit fit = LimbFit.of(FROM, TO);
    assertVector(new Vector3f(4.0F, 7.0F, -1.0F), fit.map(new Vector3f(-1.0F, 7.0F, 2.0F)));
    assertVector(new Vector3f(8.0F, -2.0F, 2.0F), fit.map(new Vector3f(1.0F, -2.0F, 3.0F)));
  }

  @Test
  @DisplayName("applying a fit to a matrix moves points as map does")
  void applyMatchesMap() {
    final LimbFit fit = LimbFit.of(FROM, TO);
    final MatrixStack stack = new MatrixStack();
    fit.apply(stack);
    final Vector3f point = new Vector3f(0.3F, 1.7F, 2.6F);
    final Vector4f moved = stack.peek().getPositionMatrix().transform(new Vector4f(point, 1.0F));
    assertVector(fit.map(point), new Vector3f(moved.x(), moved.y(), moved.z()));
  }

  @Test
  @DisplayName("a cross-section with no width or depth cannot be fitted")
  void flat() {
    final LimbMesh.Bounds flat =
        new LimbMesh.Bounds(new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f(1.0F, 4.0F, 2.0F));
    assertEquals(LimbFit.NONE, LimbFit.of(flat, TO));
  }
}
