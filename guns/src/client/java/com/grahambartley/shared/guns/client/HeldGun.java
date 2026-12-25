package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.client.model.AssembledGunModel;
import com.grahambartley.shared.guns.rule.Muzzle;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public record HeldGun(
    LivingEntity holder,
    ItemStack stack,
    ModelTransformationMode mode,
    boolean leftHanded,
    MatrixStack matrices,
    Optional<BakedModel> drawn) {

  private static final double PIXELS = 16.0;

  Hand hand() {
    return hand(holder.getMainArm(), leftHanded);
  }

  static Hand hand(final Arm mainArm, final boolean leftHanded) {
    return Muzzle.rightArm(mainArm, Hand.MAIN_HAND) != leftHanded ? Hand.MAIN_HAND : Hand.OFF_HAND;
  }

  Optional<Vector3f> barrel(
      final int holderId, final boolean mainHand, final Optional<Vec3d> pixels) {
    final boolean held =
        mode.isFirstPerson()
            || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
            || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
    return held && holderId == holder.getId() && mainHand == (hand() == Hand.MAIN_HAND)
        ? pixels.map(this::onModel)
        : Optional.empty();
  }

  private Vector3f onModel(final Vec3d pixels) {
    final BakedModel model =
        drawn.orElseGet(
            () ->
                MinecraftClient.getInstance()
                    .getItemRenderer()
                    .getModel(stack, holder.getWorld(), holder, holder.getId() + mode.ordinal()));
    matrices.push();
    model.getTransformation().getTransformation(mode).apply(leftHanded, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    final Vector3f at =
        matrices
            .peek()
            .getPositionMatrix()
            .transformPosition(
                pixels
                    .add(AssembledGunModel.muzzleMove(model))
                    .multiply(1.0 / PIXELS)
                    .toVector3f());
    matrices.pop();
    return at;
  }

  static Vector4f onScreen(final Vector3fc inHand, final Matrix4fc handToScreen) {
    return handToScreen.transform(new Vector4f(inHand, 1.0F));
  }

  static Vector3f inWorld(final Vector4fc onScreen, final Matrix4fc worldToScreen) {
    final Matrix3f acrossUpAndAway =
        new Matrix3f(
            worldToScreen.m00(),
            worldToScreen.m01(),
            worldToScreen.m03(),
            worldToScreen.m10(),
            worldToScreen.m11(),
            worldToScreen.m13(),
            worldToScreen.m20(),
            worldToScreen.m21(),
            worldToScreen.m23());
    return acrossUpAndAway
        .invert()
        .transform(
            new Vector3f(
                onScreen.x() - worldToScreen.m30(),
                onScreen.y() - worldToScreen.m31(),
                onScreen.w() - worldToScreen.m33()));
  }
}
