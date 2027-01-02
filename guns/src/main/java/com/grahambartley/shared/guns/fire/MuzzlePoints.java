package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.rule.Muzzle;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public record MuzzlePoints(LivingEntity holder, Vec3d onBody, Vec3d inOwnView) {

  static final double SHORT_OF_A_BLOCK = 0.9;

  public static MuzzlePoints ofShot(final LivingEntity shooter, final Hand hand) {
    final Vec3d eye = shooter.getEyePos();
    final MuzzlePoints points = of(shooter, hand, eye, shooter.getPitch(), shooter.getYaw());
    return new MuzzlePoints(
        shooter,
        outOfBlocks(shooter, eye, points.onBody()),
        outOfBlocks(shooter, eye, points.inOwnView()));
  }

  public static Vec3d outOfBlocks(final LivingEntity shooter, final Vec3d eye, final Vec3d muzzle) {
    final BlockHitResult hit =
        shooter
            .getWorld()
            .raycast(
                new RaycastContext(
                    eye,
                    muzzle,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    shooter));
    return hit.getType() == HitResult.Type.MISS ? muzzle : eye.lerp(hit.getPos(), SHORT_OF_A_BLOCK);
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
        eye.add(Muzzle.offset(pitch, yaw, rightArm, stance(holder), 0.0)),
        eye.add(Muzzle.offset(pitch, yaw, rightArm, Muzzle.Stance.UPRIGHT, Aims.share(holder))));
  }

  private static Muzzle.Stance stance(final LivingEntity holder) {
    if (!isDrawnLyingDown(holder)) {
      return Muzzle.Stance.UPRIGHT;
    }
    return holder.isTouchingWater() ? Muzzle.Stance.SWIMMING : Muzzle.Stance.CRAWLING;
  }

  private static boolean isDrawnLyingDown(final LivingEntity holder) {
    return holder instanceof PlayerEntity && holder.isInSwimmingPose();
  }

  public Vec3d seenBy(final ServerPlayerEntity viewer) {
    return seen(viewer.getCameraEntity() == holder);
  }

  public Vec3d seen(final boolean ownView) {
    return ownView ? inOwnView : onBody;
  }
}
