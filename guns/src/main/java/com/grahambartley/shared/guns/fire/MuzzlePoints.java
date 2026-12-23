package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.rule.Muzzle;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public record MuzzlePoints(LivingEntity holder, Vec3d onBody, Vec3d inOwnView) {

  public static MuzzlePoints ofShot(final LivingEntity shooter, final Hand hand) {
    return of(shooter, hand, shooter.getEyePos(), shooter.getPitch(), shooter.getYaw());
  }

  public static MuzzlePoints drawn(
      final LivingEntity holder, final Hand hand, final float tickDelta) {
    return of(
        holder,
        hand,
        holder.getCameraPosVec(tickDelta),
        holder.getPitch(tickDelta),
        holder.getYaw(tickDelta));
  }

  private static MuzzlePoints of(
      final LivingEntity holder,
      final Hand hand,
      final Vec3d eye,
      final float pitch,
      final float yaw) {
    final boolean rightArm = Muzzle.rightArm(holder.getMainArm(), hand);
    return new MuzzlePoints(
        holder,
        eye.add(Muzzle.offset(pitch, yaw, rightArm, stance(holder))),
        eye.add(Muzzle.offset(pitch, yaw, rightArm, Muzzle.Stance.UPRIGHT)));
  }

  private static Muzzle.Stance stance(final LivingEntity holder) {
    if (!(holder instanceof PlayerEntity) || !holder.isInSwimmingPose()) {
      return Muzzle.Stance.UPRIGHT;
    }
    return holder.isTouchingWater() ? Muzzle.Stance.SWIMMING : Muzzle.Stance.CRAWLING;
  }

  public Vec3d seenBy(final ServerPlayerEntity viewer) {
    return seen(viewer.getCameraEntity() == holder);
  }

  public Vec3d seen(final boolean ownView) {
    return ownView ? inOwnView : onBody;
  }
}
