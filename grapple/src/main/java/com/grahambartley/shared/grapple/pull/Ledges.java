package com.grahambartley.shared.grapple.pull;

import com.grahambartley.shared.grapple.api.GrappleLedge;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Ledges {

  static final double CLEAR_HEIGHT = 2.0;
  private static final double SIGHT_BEYOND_RANGE = 2.0;
  private static final double TOUCHING = 1.0e-7;
  private static final float FOOTING = 0.01F;

  private Ledges() {}

  public static Optional<GrappleLedge> lookedAt(final PlayerEntity player, final double range) {
    final BlockHitResult hit = sight(player, range + SIGHT_BEYOND_RANGE);
    if (hit.getType() != HitResult.Type.BLOCK || !isEdge(player, hit)) {
      return Optional.empty();
    }
    final BlockPos block = hit.getBlockPos();
    return standingOn(player, block)
        .map(standing -> new GrappleLedge(block, edgeOf(hit, standing), standing))
        .filter(ledge -> isWithinRange(player, ledge.edge(), range));
  }

  public static Optional<LedgeRoute> routeOnto(
      final PlayerEntity player, final BlockPos block, final Vec3d target) {
    return routesOnto(player, block)
        .min(
            Comparator.comparing((LedgeRoute route) -> !route.isFacing(player.getPos()))
                .thenComparingDouble(route -> route.inFront().squaredDistanceTo(target)));
  }

  public static boolean isWithinRange(
      final PlayerEntity player, final Vec3d target, final double range) {
    return range > 0.0 && player.getBoundingBox().getCenter().distanceTo(target) <= range;
  }

  public static boolean canStepOnto(final PlayerEntity player, final Vec3d standing) {
    final Box way = player.getBoundingBox().stretch(standing.subtract(player.getPos()));
    return holdsFeet(player, standing)
        && hasRoom(player, standing)
        && player.getWorld().isSpaceEmpty(player, way.contract(TOUCHING));
  }

  private static Optional<Vec3d> standingOn(final PlayerEntity player, final BlockPos block) {
    final World world = player.getWorld();
    if (!TargetBlocks.canHold(world, block)) {
      return Optional.empty();
    }
    final double top =
        world.getBlockState(block).getCollisionShape(world, block).getMax(Direction.Axis.Y);
    final Vec3d standing = Vec3d.ofBottomCenter(block).add(0.0, top, 0.0);
    return holdsFeet(player, standing) && hasRoom(player, standing)
        ? Optional.of(standing)
        : Optional.empty();
  }

  private static Stream<LedgeRoute> routesOnto(final PlayerEntity player, final BlockPos block) {
    return standingOn(player, block).stream()
        .flatMap(
            standing ->
                Direction.Type.HORIZONTAL.stream()
                    .map(side -> new LedgeRoute(standing, side, player.getWidth())))
        .filter(route -> route.isOpenTo(player.getPos()) && isOpen(player, block, route));
  }

  private static boolean isOpen(
      final PlayerEntity player, final BlockPos block, final LedgeRoute route) {
    final Vec3d front = route.inFront();
    final double height = front.getY() - block.getY() + CLEAR_HEIGHT;
    final Box space =
        EntityDimensions.fixed(player.getWidth(), (float) height)
            .getBoxAt(front.withAxis(Direction.Axis.Y, block.getY()))
            .contract(TOUCHING);
    return player.getWorld().isSpaceEmpty(player, space);
  }

  private static boolean holdsFeet(final PlayerEntity player, final Vec3d standing) {
    final Box underfoot =
        EntityDimensions.fixed(player.getWidth(), FOOTING)
            .getBoxAt(standing.subtract(0.0, FOOTING, 0.0))
            .contract(TOUCHING);
    return player.getWorld().getBlockCollisions(player, underfoot).iterator().hasNext();
  }

  private static boolean hasRoom(final PlayerEntity player, final Vec3d standing) {
    final EntityDimensions body = player.getDimensions(EntityPose.STANDING);
    final Box space =
        EntityDimensions.fixed(body.width(), (float) Math.max(CLEAR_HEIGHT, body.height()))
            .getBoxAt(standing)
            .contract(TOUCHING);
    return player.getWorld().isSpaceEmpty(player, space) && !player.getWorld().containsFluid(space);
  }

  private static BlockHitResult sight(final PlayerEntity player, final double reach) {
    final Vec3d eyes = player.getEyePos();
    return player
        .getWorld()
        .raycast(
            new RaycastContext(
                eyes,
                eyes.add(player.getRotationVec(1.0F).multiply(reach)),
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                player));
  }

  private static boolean isEdge(final PlayerEntity player, final BlockHitResult hit) {
    final Direction face = hit.getSide();
    return face != Direction.DOWN
        && routesOnto(player, hit.getBlockPos())
            .anyMatch(route -> face == Direction.UP || face == route.side());
  }

  private static Vec3d edgeOf(final BlockHitResult hit, final Vec3d standing) {
    return new Vec3d(hit.getPos().getX(), standing.getY(), hit.getPos().getZ());
  }
}
