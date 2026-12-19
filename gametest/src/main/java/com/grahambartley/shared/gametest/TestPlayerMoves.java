package com.grahambartley.shared.gametest;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class TestPlayerMoves {

  private static final double GROUND_PROBE = 1.0E-3;

  private TestPlayerMoves() {}

  public static void moveTo(TestContext context, ServerPlayerEntity player, BlockPos relative) {
    moveTo(context, player, Vec3d.ofBottomCenter(relative));
  }

  public static void moveTo(TestContext context, ServerPlayerEntity player, Vec3d relative) {
    Vec3d absolute = context.getAbsolute(relative);
    player.refreshPositionAndAngles(
        absolute.x, absolute.y, absolute.z, player.getYaw(), player.getPitch());
    settle(player);
  }

  public static void moveTo(
      TestContext context, ServerPlayerEntity player, Vec3d relative, float yaw, float pitch) {
    Vec3d absolute = context.getAbsolute(relative);
    player.refreshPositionAndAngles(
        absolute.x, absolute.y, absolute.z, Facing.rotateYaw(yaw, context.getRotation()), pitch);
    settle(player);
  }

  public static void face(TestContext context, ServerPlayerEntity player, float yaw, float pitch) {
    float absoluteYaw = Facing.rotateYaw(yaw, context.getRotation());
    player.setYaw(absoluteYaw);
    player.setHeadYaw(absoluteYaw);
    player.setBodyYaw(absoluteYaw);
    player.setPitch(pitch);
  }

  public static void face(TestContext context, ServerPlayerEntity player, Direction direction) {
    face(context, player, Facing.yawOf(direction), 0.0F);
  }

  private static void settle(ServerPlayerEntity player) {
    player.setVelocity(Vec3d.ZERO);
    player.setHeadYaw(player.getYaw());
    player.setBodyYaw(player.getYaw());
    Box body = player.getBoundingBox();
    Box underFeet =
        new Box(body.minX, body.minY - GROUND_PROBE, body.minZ, body.maxX, body.minY, body.maxZ);
    player.setOnGround(!player.getWorld().isSpaceEmpty(player, underFeet));
  }
}
