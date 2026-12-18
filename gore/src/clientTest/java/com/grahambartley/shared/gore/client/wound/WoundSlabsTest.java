package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import com.grahambartley.shared.gore.client.body.TestModels;
import java.util.function.BiConsumer;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.ZombieEntity;
import org.joml.Matrix4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WoundSlabsTest {

  private static final float CLOSE = 1.0e-5F;

  private static ZombieEntityModel<ZombieEntity> posed() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    zombie.body.yaw = 0.3F;
    zombie.body.pivotY = 1.5F;
    zombie.rightLeg.pitch = 0.6F;
    zombie.rightLeg.pivotZ = 2.0F;
    zombie.leftLeg.pitch = -0.4F;
    zombie.leftLeg.pivotX = 3.5F;
    return zombie;
  }

  private static ModelPart named(final ZombieEntityModel<ZombieEntity> zombie, final String name) {
    return switch (name) {
      case "body" -> zombie.body;
      case "right_leg" -> zombie.rightLeg;
      case "left_leg" -> zombie.leftLeg;
      default -> throw new IllegalArgumentException(name);
    };
  }

  private static Matrix4f matrix(
      final BiConsumer<MatrixStack, ModelPart> move, final ModelPart on) {
    final MatrixStack stack = new MatrixStack();
    move.accept(stack, on);
    return stack.peek().getPositionMatrix();
  }

  @ParameterizedTest(name = "{0} on the {1}")
  @CsvSource({
    "HEAD, body",
    "RIGHT_ARM, body",
    "LEFT_ARM, body",
    "RIGHT_LEG, right_leg",
    "LEFT_LEG, left_leg"
  })
  @DisplayName("a wound drawn in the rig sits on the body for the head and arms, else by its leg")
  void inRig(final BodyPart part, final String on) {
    final ZombieEntityModel<ZombieEntity> zombie = posed();
    final HumanoidParts parts = HumanoidParts.biped(zombie);
    final MatrixStack stack = new MatrixStack();
    WoundSlabs.inRig(stack, parts, part);
    final BiConsumer<MatrixStack, ModelPart> expected =
        on.equals("body") ? VanillaRigSpace::onPart : VanillaRigSpace::besidePart;
    assertTrue(stack.peek().getPositionMatrix().equals(matrix(expected, named(zombie, on)), CLOSE));
  }

  @ParameterizedTest(name = "{0} on the {1}")
  @CsvSource({
    "HEAD, body",
    "RIGHT_ARM, body",
    "LEFT_ARM, body",
    "RIGHT_LEG, right_leg",
    "LEFT_LEG, left_leg"
  })
  @DisplayName("a stump drawn in the model follows the body for the head and arms, else its leg")
  void inModel(final BodyPart part, final String on) {
    final ZombieEntityModel<ZombieEntity> zombie = posed();
    final HumanoidParts parts = HumanoidParts.biped(zombie);
    final MatrixStack stack = new MatrixStack();
    WoundSlabs.inModel(stack, parts, part);
    final BiConsumer<MatrixStack, ModelPart> expected =
        on.equals("body") ? VanillaRigSpace::alongPart : VanillaRigSpace::withPart;
    assertTrue(stack.peek().getPositionMatrix().equals(matrix(expected, named(zombie, on)), CLOSE));
  }
}
