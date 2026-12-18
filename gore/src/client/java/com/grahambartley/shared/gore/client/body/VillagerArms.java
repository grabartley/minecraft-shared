package com.grahambartley.shared.gore.client.body;

import com.grahambartley.shared.gore.body.BodyPart;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.util.math.MathHelper;

public final class VillagerArms {

  public static final String RIGHT = "grahambartley_gore_right_arm";
  public static final String LEFT = "grahambartley_gore_left_arm";

  static final float SHOULDER_X = 5.0F;
  static final float SHOULDER_Y = 2.0F;
  static final float SWING_RATE = 0.6662F;

  private VillagerArms() {}

  public static void addTo(final ModelPartData root) {
    root.addChild(
        RIGHT,
        ModelPartBuilder.create()
            .uv(44, 22)
            .cuboid(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
            .uv(40, 38)
            .cuboid(-3.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F),
        ModelTransform.pivot(-SHOULDER_X, SHOULDER_Y, 0.0F));
    root.addChild(
        LEFT,
        ModelPartBuilder.create()
            .mirrored()
            .uv(44, 22)
            .cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
            .uv(40, 38)
            .cuboid(-1.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F),
        ModelTransform.pivot(SHOULDER_X, SHOULDER_Y, 0.0F));
  }

  public static boolean present(final ModelPart root) {
    return root.hasChild(RIGHT) && root.hasChild(LEFT);
  }

  public static void rest(final ModelPart root) {
    if (present(root)) {
      root.getChild(RIGHT).visible = false;
      root.getChild(LEFT).visible = false;
    }
  }

  public static void pose(final ModelPart root, final float limbAngle, final float limbDistance) {
    if (present(root)) {
      swing(root.getChild(RIGHT), BodyPart.RIGHT_ARM, limbAngle, limbDistance);
      swing(root.getChild(LEFT), BodyPart.LEFT_ARM, limbAngle, limbDistance);
    }
  }

  public static float pitch(final BodyPart arm, final float limbAngle, final float limbDistance) {
    final float phase = arm == BodyPart.RIGHT_ARM ? MathHelper.PI : 0.0F;
    return MathHelper.cos(limbAngle * SWING_RATE + phase) * limbDistance;
  }

  private static void swing(
      final ModelPart part, final BodyPart arm, final float limbAngle, final float limbDistance) {
    part.pitch = pitch(arm, limbAngle, limbDistance);
    part.yaw = 0.0F;
    part.roll = 0.0F;
  }
}
