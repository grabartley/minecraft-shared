package com.grahambartley.shared.guns.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class BarrelPoint {

  static final double PIXELS = 16.0;

  private BarrelPoint() {}

  static boolean held(final ModelTransformationMode mode) {
    return mode.isFirstPerson()
        || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
        || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
  }

  static Vector3f onModel(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices,
      final Vec3d pixels) {
    matrices.push();
    MinecraftClient.getInstance()
        .getItemRenderer()
        .getModel(stack, holder.getWorld(), holder, holder.getId() + mode.ordinal())
        .getTransformation()
        .getTransformation(mode)
        .apply(leftHanded, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    final Vector3f at =
        matrices
            .peek()
            .getPositionMatrix()
            .transformPosition(pixels.multiply(1.0 / PIXELS).toVector3f());
    matrices.pop();
    return at;
  }

  static Vector3f inWorld(
      final Vector3fc inHandView,
      final Vector3fc forward,
      final float handZoom,
      final float worldZoom) {
    final Vector3f ahead = new Vector3f(forward).mul(inHandView.dot(forward));
    return new Vector3f(inHandView).sub(ahead).mul(handZoom / worldZoom).add(ahead);
  }
}
