package com.grahambartley.shared.gametest;

import net.minecraft.block.BlockState;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class ClientPhysics {

  private static final float AIR_DRAG = 0.91F;
  private static final float FALL_DRAG = 0.98F;
  private static final double SLOWEST_FALL_GRAVITY = 0.01;
  private static final double LEVITATION_PER_LEVEL = 0.05;
  private static final double LEVITATION_PULL = 0.2;
  private static final double STILL = 0.003;

  private ClientPhysics() {}

  static Vec3d afterMoving(
      ServerPlayerEntity player, Vec3d velocity, Vec3d moved, float horizontalDrag) {
    Vec3d free = unblocked(velocity, moved);
    StatusEffectInstance levitation = player.getStatusEffect(StatusEffects.LEVITATION);
    double pulled =
        levitation == null
            ? free.y - gravity(player, velocity.y)
            : levitated(free.y, levitation.getAmplifier());
    return new Vec3d(free.x * horizontalDrag, pulled * FALL_DRAG, free.z * horizontalDrag);
  }

  static Vec3d unblocked(Vec3d velocity, Vec3d moved) {
    return new Vec3d(
        MathHelper.approximatelyEquals(velocity.x, moved.x) ? velocity.x : 0.0,
        moved.y == velocity.y ? velocity.y : 0.0,
        MathHelper.approximatelyEquals(velocity.z, moved.z) ? velocity.z : 0.0);
  }

  static float dragUnder(ServerPlayerEntity player, boolean onGround) {
    BlockState underfoot = player.getWorld().getBlockState(player.getVelocityAffectingPos());
    return drag(onGround, underfoot.getBlock().getSlipperiness());
  }

  static float drag(boolean onGround, float slipperiness) {
    return onGround ? slipperiness * AIR_DRAG : AIR_DRAG;
  }

  static double levitated(double rise, int amplifier) {
    return rise + (LEVITATION_PER_LEVEL * (amplifier + 1) - rise) * LEVITATION_PULL;
  }

  static double fallGravity(double gravity, double rise, boolean slowFalling) {
    return slowFalling && rise <= 0.0 ? Math.min(gravity, SLOWEST_FALL_GRAVITY) : gravity;
  }

  static Vec3d settled(Vec3d velocity) {
    return new Vec3d(settled(velocity.x), settled(velocity.y), settled(velocity.z));
  }

  private static double settled(double speed) {
    return Math.abs(speed) < STILL ? 0.0 : speed;
  }

  private static double gravity(ServerPlayerEntity player, double rise) {
    return fallGravity(
        player.getFinalGravity(), rise, player.hasStatusEffect(StatusEffects.SLOW_FALLING));
  }
}
