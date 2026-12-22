package com.grahambartley.shared.guns.fire;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class Rays {

  private Rays() {}

  public static Vec3d stop(final BlockHitResult block, final Vec3d end) {
    return block.getType() == HitResult.Type.MISS ? end : block.getPos();
  }

  public static EntityHitResult firstEntity(
      final Entity shooter, final Vec3d eye, final Vec3d stop) {
    return ProjectileUtil.raycast(
        shooter,
        eye,
        stop,
        new Box(eye, stop).expand(1.0),
        candidate ->
            candidate != shooter
                && !candidate.isSpectator()
                && candidate.canHit()
                && !shooter.isConnectedThroughVehicle(candidate),
        eye.squaredDistanceTo(stop));
  }
}
