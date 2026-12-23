package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.rule.Muzzle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public record MuzzlePoints(LivingEntity holder, Vec3d onBody, Vec3d inOwnView) {

  public static MuzzlePoints of(final LivingEntity holder, final Hand hand, final float tickDelta) {
    return new MuzzlePoints(
        holder,
        at(holder, hand, tickDelta, holder instanceof PlayerEntity && holder.isInSwimmingPose()),
        at(holder, hand, tickDelta, false));
  }

  private static Vec3d at(
      final LivingEntity holder, final Hand hand, final float tickDelta, final boolean lying) {
    return holder
        .getCameraPosVec(tickDelta)
        .add(
            Muzzle.offset(
                holder.getRotationVec(tickDelta),
                holder.getYaw(tickDelta),
                Muzzle.rightArm(holder.getMainArm(), hand),
                lying));
  }

  public Vec3d seenBy(final Entity viewer) {
    return seen(viewer == holder);
  }

  public Vec3d seen(final boolean ownView) {
    return ownView ? inOwnView : onBody;
  }
}
