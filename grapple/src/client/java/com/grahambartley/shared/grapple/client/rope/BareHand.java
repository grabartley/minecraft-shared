package com.grahambartley.shared.grapple.client.rope;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class BareHand {

  private static final Vec3d BELOW_VIEW = new Vec3d(0.45, -1.1, 0.7);
  private static final Vec3d ON_BODY = new Vec3d(0.35, -0.9, 0.3);

  private BareHand() {}

  static Vec3d at(
      final WorldRenderContext context,
      final PlayerEntity player,
      final Arm arm,
      final boolean firstPerson) {
    final double side = arm == Arm.RIGHT ? 1.0 : -1.0;
    if (firstPerson) {
      final Camera camera = context.camera();
      return camera
          .getPos()
          .add(new Vec3d(camera.getDiagonalPlane()).multiply(-side * BELOW_VIEW.getX()))
          .add(new Vec3d(camera.getVerticalPlane()).multiply(BELOW_VIEW.getY()))
          .add(new Vec3d(camera.getHorizontalPlane()).multiply(BELOW_VIEW.getZ()));
    }
    final float tickDelta = context.tickCounter().getTickDelta(true);
    final float yaw = MathHelper.lerpAngleDegrees(tickDelta, player.prevBodyYaw, player.bodyYaw);
    final Vec3d fromEyes =
        new Vec3d(-side * ON_BODY.getX(), ON_BODY.getY(), ON_BODY.getZ())
            .multiply(player.getScale())
            .rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE);
    return player.getCameraPosVec(tickDelta).add(fromEyes);
  }
}
