package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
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

  private static Vector3f drawn(final Transformation view, final float at) {
    final MatrixStack matrices = new MatrixStack();
    view.apply(false, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    return matrices.peek().getPositionMatrix().transformPosition(new Vector3f(at, at, at));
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
