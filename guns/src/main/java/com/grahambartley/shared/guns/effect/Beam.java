package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.fire.Rays;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.rule.Segment;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public record Beam(
    Vec3d eye, MuzzlePoints muzzle, Vec3d to, @Nullable BlockPos block, @Nullable Entity target) {

  public static final double OFF_THE_SURFACE = 0.02;
  static final double CHUNK_STEP = 8.0;
  static final double ON_THE_SPOT = 0.1;

  public static Beam blocks(
      final LivingEntity holder, final Hand hand, final double range, final float tickDelta) {
    final Vec3d eye = holder.getCameraPosVec(tickDelta);
    final Vec3d end = end(holder, eye, range, tickDelta);
    final BlockHitResult hit = sightline(holder, eye, end);
    final Vec3d to = Rays.stop(hit, end);
    return new Beam(
        eye,
        MuzzlePoints.drawn(holder, hand, tickDelta),
        to,
        hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos().toImmutable(),
        null);
  }

  public static Beam first(
      final LivingEntity holder, final Hand hand, final double range, final float tickDelta) {
    final Beam blocks = blocks(holder, hand, range, tickDelta);
    final EntityHitResult struck = Rays.firstEntity(holder, blocks.eye(), blocks.to());
    return struck == null
        ? blocks
        : new Beam(blocks.eye(), blocks.muzzle(), struck.getPos(), null, struck.getEntity());
  }

  public Vec3d from() {
    return seenFrom(false);
  }

  public Vec3d seenFrom(final boolean ownView) {
    return Muzzle.towards(eye, muzzle.seen(ownView), to);
  }

  public Vec3d leaving(final LivingEntity holder, final Vec3d barrel) {
    final Vec3d aim = to.subtract(eye).normalize();
    final double furthest = to.distanceTo(eye) - OFF_THE_SURFACE;
    if (furthest <= 0.0) {
      return eye;
    }
    final double ahead = barrel.subtract(eye).dotProduct(aim);
    final Vec3d start = ahead > furthest ? eye.lerp(barrel, furthest / ahead) : barrel;
    final Vec3d level = eye.add(aim.multiply(MathHelper.clamp(ahead, 0.0, furthest)));
    return sightline(holder, level, start).getType() == HitResult.Type.MISS
        ? start
        : wayIn(holder, start);
  }

  private Vec3d wayIn(final LivingEntity holder, final Vec3d start) {
    final BlockHitResult hit = sightline(holder, eye, start);
    return hit.getType() == HitResult.Type.MISS
        ? start
        : hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(OFF_THE_SURFACE));
  }

  static boolean clear(final LivingEntity viewer, final Vec3d eye, final Vec3d point) {
    final BlockHitResult hit = sightline(viewer, eye, point);
    return hit.getType() == HitResult.Type.MISS || hit.getPos().isInRange(point, ON_THE_SPOT);
  }

  private static BlockHitResult sightline(
      final LivingEntity viewer, final Vec3d from, final Vec3d to) {
    return viewer
        .getWorld()
        .raycast(
            new RaycastContext(
                from,
                to,
                RaycastContext.ShapeType.VISUAL,
                RaycastContext.FluidHandling.NONE,
                viewer));
  }

  private static Vec3d end(
      final LivingEntity holder, final Vec3d eye, final double range, final float tickDelta) {
    final List<Vec3d> steps =
        Segment.points(eye, eye.add(holder.getRotationVec(tickDelta).multiply(range)), CHUNK_STEP);
    Vec3d last = eye;
    for (final Vec3d step : steps) {
      if (!loaded(holder.getWorld(), step)) {
        return last;
      }
      last = step;
    }
    return last;
  }

  private static boolean loaded(final World world, final Vec3d at) {
    return world.isChunkLoaded(
        ChunkSectionPos.getSectionCoord(at.x), ChunkSectionPos.getSectionCoord(at.z));
  }
}
