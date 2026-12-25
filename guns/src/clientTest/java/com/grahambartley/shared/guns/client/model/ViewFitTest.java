package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ViewFitTest {

  private static final float ROUNDING = 1.0E-5F;
  private static final Transformation VIEW =
      new Transformation(
          new Vector3f(30, 100, 20), new Vector3f(0.1F, 0.2F, 0), new Vector3f(0.5F, 0.5F, 0.5F));

  private static List<BakedQuad> gun(final float muzzle) {
    final Sprite steel = TestSprites.sprite(Identifier.of("test", "item/steel"), 0, 0);
    return List.of(TestSprites.quad(steel, muzzle), TestSprites.quad(steel, 1.0F));
  }

  private static List<BakedQuad> box(
      final float left, final float bottom, final float right, final float top) {
    final Sprite steel = TestSprites.sprite(Identifier.of("test", "item/steel"), 0, 0);
    return List.of(
        TestSprites.quad(steel, left, bottom, 0.5F), TestSprites.quad(steel, right, top, 0.5F));
  }

  private static Vector3f drawn(final Transformation view, final float at) {
    final MatrixStack matrices = new MatrixStack();
    view.apply(false, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    return matrices.peek().getPositionMatrix().transformPosition(new Vector3f(at, at, at));
  }

  private static void assertDrawn(final float x, final float y, final Vector3f drawn) {
    assertEquals(x, drawn.x(), ROUNDING);
    assertEquals(y, drawn.y(), ROUNDING);
  }

  @Test
  @DisplayName("a longer gun is drawn between the same two points as the gun it was made from")
  void longer() {
    final Transformation fitted = ViewFit.fitted(VIEW, gun(0.0F), gun(-1.0F));
    for (final float[] ends : new float[][] {{0.0F, -1.0F}, {1.0F, 1.0F}}) {
      final Vector3f before = drawn(VIEW, ends[0]);
      final Vector3f after = drawn(fitted, ends[1]);
      assertEquals(before.x(), after.x(), ROUNDING);
      assertEquals(before.y(), after.y(), ROUNDING);
    }
  }

  @Test
  @DisplayName("a gun that is no bigger keeps its view")
  void noBigger() {
    assertSame(VIEW, ViewFit.fitted(VIEW, gun(-1.0F), gun(0.0F)));
  }

  @Test
  @DisplayName("a wide gun keeps its view while a scope stays in the square around it")
  void scopeInside() {
    assertSame(
        Transformation.IDENTITY,
        ViewFit.fitted(Transformation.IDENTITY, box(0, 0.25F, 1, 0.5F), box(0, 0.25F, 1, 0.8125F)));
  }

  @Test
  @DisplayName("a wide gun with a scope that leaves the square is moved back without shrinking")
  void scopeOutside() {
    final Transformation fitted =
        ViewFit.fitted(Transformation.IDENTITY, box(0, 0.25F, 1, 0.5F), box(0, 0.25F, 1, 1));
    assertEquals(new Vector3f(1.0F), fitted.scale);
    assertDrawn(0, -0.25F, fitted.translation);
  }

  @Test
  @DisplayName("a gun as long as before but further along is moved back to where it was")
  void sameLengthMoved() {
    final Transformation fitted =
        ViewFit.fitted(Transformation.IDENTITY, box(0, 0, 1, 0.25F), box(-0.25F, 0, 0.75F, 0.25F));
    assertEquals(new Vector3f(1.0F), fitted.scale);
    assertDrawn(0.25F, 0, fitted.translation);
  }

  @ParameterizedTest(name = "{0}: scale {4}")
  @CsvSource({
    "a shorter gun that is moved back is never drawn bigger, -0.5, 0, 0.25, 1",
    "a gun twice as long and twice as high is halved once, -1, 1, 0.5, 0.5"
  })
  @DisplayName("a gun shrinks by its longest side and never grows")
  void scale(
      final String gun, final float left, final float right, final float top, final float scale) {
    final Transformation fitted =
        ViewFit.fitted(Transformation.IDENTITY, box(0, 0, 1, 0.25F), box(left, 0, right, top));
    assertEquals(new Vector3f(scale), fitted.scale);
  }

  @Test
  @DisplayName("only the inventory and item frame views shrink, never the ones in the hand")
  void onlyFlatViews() {
    final ModelTransformation views =
        ViewFit.fitted(
            new ModelTransformation(VIEW, VIEW, VIEW, VIEW, VIEW, VIEW, VIEW, VIEW),
            gun(0.0F),
            gun(-1.0F));
    assertEquals(0.25F, views.gui.scale.x(), ROUNDING);
    assertEquals(0.25F, views.fixed.scale.x(), ROUNDING);
    assertSame(VIEW, views.firstPersonRightHand);
    assertSame(VIEW, views.thirdPersonRightHand);
    assertSame(VIEW, views.ground);
  }
}
