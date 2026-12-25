package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HeldGunTest {

  private static final Matrix4fc TURNED = new Matrix4f().rotateX(0.4F).rotateY(2.1F);
  private static final Matrix4fc STEP = new Matrix4f().translate(0.05F, -0.1F, 0.0F).rotateZ(0.05F);
  private static final Vector3f DRAWN = new Vector3f(0.4F, -0.3F, -1.1F);

  private static Matrix4f lens(final double degrees) {
    return new Matrix4f().perspective((float) Math.toRadians(degrees), 1.78F, 0.05F, 768.0F);
  }

  private static Vector3f screen(final Matrix4f lens, final Vector3f at) {
    final Vector4f shown = lens.transform(new Vector4f(at, 1.0F));
    return new Vector3f(shown.x, shown.y, shown.z).div(shown.w);
  }

  private static Vector3f inWorld(
      final Vector3f inHand, final Matrix4fc handToScreen, final Matrix4fc worldToScreen) {
    return HeldGun.inWorld(HeldGun.onScreen(inHand, handToScreen), worldToScreen);
  }

  @Test
  @DisplayName(
      "a barrel lands where the hand's view draws it, whatever the zoom, the turn and the step")
  void sameSpot() {
    final Vector3f stepped = STEP.transformPosition(new Vector3f(DRAWN));
    final Vector3f inHand = new Matrix4f(TURNED).invert().transformPosition(new Vector3f(stepped));
    final Vector3f inWorld =
        inWorld(inHand, lens(70.0).mul(TURNED), lens(110.0).mul(STEP).mul(TURNED));
    final Vector3f seen = TURNED.transformPosition(new Vector3f(inWorld));
    assertTrue(screen(lens(70.0), stepped).equals(screen(lens(110.0).mul(STEP), seen), 1.0E-4F));
  }

  @Test
  @DisplayName("a barrel keeps its distance from the eye when a shader flattens the hand's depth")
  void flattenedHand() {
    final Matrix4f flattened = new Matrix4f().scale(1.0F, 1.0F, 0.125F).mul(lens(70.0));
    assertTrue(inWorld(DRAWN, flattened, lens(70.0)).equals(DRAWN, 1.0E-5F));
  }

  @Test
  @DisplayName("a barrel stays put when both views are the same")
  void sameView() {
    final Matrix4f view = lens(70.0).mul(TURNED);
    final Vector3f inHand = new Matrix4f(TURNED).invert().transformPosition(new Vector3f(DRAWN));
    assertTrue(inWorld(inHand, view, view).equals(inHand, 1.0E-3F));
  }

  @ParameterizedTest
  @CsvSource({
    "RIGHT, false, MAIN_HAND",
    "RIGHT, true, OFF_HAND",
    "LEFT, true, MAIN_HAND",
    "LEFT, false, OFF_HAND"
  })
  @DisplayName("a gun drawn on the holder's main arm is in their main hand")
  void hand(final Arm mainArm, final boolean leftHanded, final Hand hand) {
    assertEquals(hand, HeldGun.hand(mainArm, leftHanded));
  }

  @Test
  @DisplayName("the barrel follows the transform of the model drawn in the hand")
  void drawnModel() {
    final Transformation raised =
        new Transformation(new Vector3f(), new Vector3f(0.0F, 0.5F, 0.0F), new Vector3f(2.0F));
    final ModelTransformation views = mock(ModelTransformation.class);
    when(views.getTransformation(ModelTransformationMode.THIRD_PERSON_RIGHT_HAND))
        .thenReturn(raised);
    final BakedModel model = mock(BakedModel.class);
    when(model.getTransformation()).thenReturn(views);
    final LivingEntity holder = mock(LivingEntity.class);
    when(holder.getId()).thenReturn(7);
    when(holder.getMainArm()).thenReturn(Arm.RIGHT);
    final HeldGun gun =
        new HeldGun(
            holder,
            ItemStack.EMPTY,
            ModelTransformationMode.THIRD_PERSON_RIGHT_HAND,
            false,
            new MatrixStack(),
            Optional.of(model));
    final Vector3f at = gun.barrel(7, true, Optional.of(new Vec3d(8.0, 16.0, 8.0))).orElseThrow();
    assertTrue(new Vector3f(0.0F, 1.5F, 0.0F).equals(at, 1.0E-6F), at.toString());
  }
}
