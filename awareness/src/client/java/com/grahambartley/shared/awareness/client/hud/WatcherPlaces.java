package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.AwarenessChannels;
import com.grahambartley.shared.awareness.client.look.MarkerLook;
import com.grahambartley.shared.awareness.client.look.WedgeGeometry;
import com.grahambartley.shared.awareness.client.track.TrackedWatcher;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.sight.SightLine;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class WatcherPlaces {

  private static final double HALF_BLOCK = 0.5;

  private WatcherPlaces() {}

  public static void update(
      final ClientWorld world,
      final ClientPlayerEntity player,
      final Vec3d camera,
      final Collection<TrackedWatcher> watchers,
      final float now) {
    for (final TrackedWatcher watcher : watchers) {
      final Optional<Vec3d> marker = markerAt(world, watcher.ref(), 1.0F);
      final Vec3d eyes =
          eyesAt(world, watcher.ref()).orElseGet(() -> Vec3d.ofCenter(watcher.sentEyes()));
      watcher.place(marker.orElse(eyes), eyes, player.getPos().distanceTo(eyes));
      watcher.aimYaw(WedgeGeometry.worldYaw(eyes.x - camera.x, eyes.z - camera.z), now);
      watcher.markerClear(
          marker.isPresent()
              && watcher.distance() <= MarkerLook.RANGE
              && AwarenessChannels.byId(watcher.channel())
                  .map(channel -> channel.clearLine(world, camera, marker.get()))
                  .orElseGet(() -> SightLine.clear(world, camera, marker.get(), Optional.empty())));
    }
  }

  public static Optional<Vec3d> markerAt(
      final ClientWorld world, final WatcherRef ref, final float tickDelta) {
    return switch (ref) {
      case WatcherRef.EntityRef entity -> {
        final Entity found = world.getEntityById(entity.networkId());
        yield found == null
            ? Optional.empty()
            : Optional.of(aboveHead(found.getLerpedPos(tickDelta), found.getHeight()));
      }
      case WatcherRef.BlockRef block ->
          Optional.of(inFrontOf(block.at(), facing(world.getBlockState(block.at()))));
    };
  }

  private static Optional<Vec3d> eyesAt(final ClientWorld world, final WatcherRef ref) {
    return switch (ref) {
      case WatcherRef.EntityRef entity ->
          Optional.ofNullable(world.getEntityById(entity.networkId())).map(Entity::getEyePos);
      case WatcherRef.BlockRef block -> Optional.of(Vec3d.ofCenter(block.at()));
    };
  }

  private static Optional<Direction> facing(final BlockState state) {
    return facing(
        state.getOrEmpty(Properties.FACING), state.getOrEmpty(Properties.HORIZONTAL_FACING));
  }

  static Vec3d aboveHead(final Vec3d feet, final double height) {
    return feet.add(0.0, height + MarkerLook.HEAD_GAP, 0.0);
  }

  static Vec3d inFrontOf(final BlockPos block, final Optional<Direction> facing) {
    return Vec3d.ofCenter(block)
        .add(
            Vec3d.of(facing.orElse(Direction.UP).getVector())
                .multiply(HALF_BLOCK + MarkerLook.HEAD_GAP));
  }

  static Optional<Direction> facing(
      final Optional<Direction> facing, final Optional<Direction> horizontalFacing) {
    return facing.or(() -> horizontalFacing);
  }
}
