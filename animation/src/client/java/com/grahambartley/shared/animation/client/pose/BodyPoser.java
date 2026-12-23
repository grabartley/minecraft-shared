package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BodyPoser {

  static final float WAIST = 12.0F;
  static final float SHOULDERS = 2.0F;

  private static final List<RestingPart> CHANGED = new ArrayList<>();

  private BodyPoser() {}

  public static void moveRoot(
      final MatrixStack matrices, final ClipPose pose, final float modelScale) {
    final BonePose root = pose.bodyBone(Bones.ROOT);
    final Vector3f move = RigSpace.worldMove(root).mul(modelScale / RigSpace.PIXELS);
    matrices.translate(move.x, move.y, move.z);
    matrices.multiply(RigSpace.worldTurn(root));
  }

  public static void moveWithChest(
      final MatrixStack matrices, final ClipPose pose, final LyingLook lying, final float lookYaw) {
    matrices.multiplyPositionMatrix(
        torso(pose, lookYaw * lying.standing(), 1.0F / RigSpace.PIXELS));
  }

  public static void pose(
      final PlayerEntityModel<?> model, final ClipPose pose, final LyingLook lying) {
    restore();
    if (pose.body().isEmpty()) {
      return;
    }
    final float lookPitch = model.head.pitch;
    final float lookYaw = model.head.yaw;
    final Matrix4f lean = lean(pose, 1.0F);
    final Matrix4f torso = torso(pose, lookYaw * lying.standing(), 1.0F);
    final Quaternionf chest = torso.getNormalizedRotation(new Quaternionf());
    final Function<BonePose, Quaternionf> aim =
        arm -> lying.aim(chest, lookYaw, lookPitch, arm.look() * arm.turned());
    place(model.body, torso, new Vector3f(), rotation(model.body), pose.bodyBone(Bones.BODY));
    placeHead(model.head, lean, pose.bodyBone(Bones.HEAD));
    placeArm(model.rightArm, torso, aim, pose.bodyBone(Bones.arm(Arm.RIGHT)));
    placeArm(model.leftArm, torso, aim, pose.bodyBone(Bones.arm(Arm.LEFT)));
    placeLeg(model.rightLeg, pose.bodyBone(Bones.leg(Arm.RIGHT)));
    placeLeg(model.leftLeg, pose.bodyBone(Bones.leg(Arm.LEFT)));
    dress(model.hat, model.head);
    dress(model.jacket, model.body);
    dress(model.rightSleeve, model.rightArm);
    dress(model.leftSleeve, model.leftArm);
    dress(model.rightPants, model.rightLeg);
    dress(model.leftPants, model.leftLeg);
  }

  public static void restore() {
    CHANGED.forEach(RestingPart::restore);
    CHANGED.clear();
  }

  private static float look(final ClipPose pose, final Arm side) {
    final BonePose arm = pose.bodyBone(Bones.arm(side));
    return arm.look() * arm.turned();
  }

  private static Matrix4f torso(final ClipPose pose, final float lookYaw, final float unit) {
    final float look = Math.max(look(pose, Arm.RIGHT), look(pose, Arm.LEFT));
    return lean(pose, unit).rotateY(lookYaw * look);
  }

  private static Matrix4f lean(final ClipPose pose, final float unit) {
    final BonePose body = pose.bodyBone(Bones.BODY);
    return new Matrix4f()
        .translate(RigSpace.modelMove(body).mul(unit))
        .translate(0.0F, WAIST * unit, 0.0F)
        .rotate(RigSpace.modelTurn(body))
        .translate(0.0F, -WAIST * unit, 0.0F);
  }

  private static void placeHead(final ModelPart head, final Matrix4f lean, final BonePose bone) {
    final Quaternionf looking = rotation(head).slerp(new Quaternionf(), bone.still());
    place(head, lean, RigSpace.modelMove(bone), looking.mul(RigSpace.modelTurn(bone)), bone);
  }

  private static void placeArm(
      final ModelPart arm,
      final Matrix4f torso,
      final Function<BonePose, Quaternionf> aim,
      final BonePose bone) {
    final Matrix4f shoulders =
        new Matrix4f()
            .translation(torso.transformPosition(new Vector3f(0.0F, SHOULDERS, 0.0F)))
            .rotate(aim.apply(bone))
            .translate(0.0F, -SHOULDERS, 0.0F);
    place(
        arm,
        shoulders,
        RigSpace.modelMove(bone),
        RigSpace.modelTurnFrom(bone, rotation(arm)),
        bone);
  }

  private static void placeLeg(final ModelPart leg, final BonePose bone) {
    place(
        leg,
        new Matrix4f(),
        RigSpace.modelMove(bone),
        RigSpace.modelTurnFrom(bone, rotation(leg)),
        bone);
  }

  private static void place(
      final ModelPart part,
      final Matrix4f parent,
      final Vector3f move,
      final Quaternionf turn,
      final BonePose bone) {
    CHANGED.add(RestingPart.of(part));
    final Matrix4f placed =
        new Matrix4f(parent)
            .translate(part.pivotX + move.x, part.pivotY + move.y, part.pivotZ + move.z)
            .rotate(turn);
    final Vector3f pivot = placed.getTranslation(new Vector3f());
    final Vector3f angles = placed.get3x3(new Matrix3f()).getEulerAnglesZYX(new Vector3f());
    final Vector3f scale = RigSpace.scale(bone);
    part.setPivot(pivot.x, pivot.y, pivot.z);
    part.setAngles(angles.x, angles.y, angles.z);
    part.xScale *= scale.x;
    part.yScale *= scale.y;
    part.zScale *= scale.z;
  }

  private static void dress(final ModelPart clothing, final ModelPart part) {
    CHANGED.add(RestingPart.of(clothing));
    clothing.copyTransform(part);
  }

  private static Quaternionf rotation(final ModelPart part) {
    return new Quaternionf().rotationZYX(part.roll, part.yaw, part.pitch);
  }

  private record RestingPart(ModelPart part, ModelTransform place, Vector3f scale) {

    static RestingPart of(final ModelPart part) {
      return new RestingPart(
          part, part.getTransform(), new Vector3f(part.xScale, part.yScale, part.zScale));
    }

    void restore() {
      part.setTransform(place);
      part.xScale = scale.x;
      part.yScale = scale.y;
      part.zScale = scale.z;
    }
  }
}
