package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.AwarenessChannels;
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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class WatcherPlaces {

  private WatcherPlaces() {}

  public static void update(
      final ClientWorld world,
      final ClientPlayerEntity player,
      final Vec3d camera,
      final Collection<TrackedWatcher> watchers,
      final float now) {
    final Vec3d playerEyes = player.getEyePos();
    for (final TrackedWatcher watcher : watchers) {
      final Optional<Vec3d> marker = markerAt(world, watcher.ref(), 1.0F);
      if (marker.isEmpty()) {
        continue;
      }
      final Vec3d eyes = eyesAt(world, watcher.ref()).orElse(marker.get());
      watcher.place(marker.get(), eyes, player.getPos().distanceTo(eyes));
      watcher.aimYaw(WedgeGeometry.worldYaw(eyes.x - camera.x, eyes.z - camera.z), now);
      watcher.markerClear(
          watcher.distance() <= MarkerLook.RANGE
              && SightLine.clear(
                  world,
                  camera,
                  marker.get(),
                  AwarenessChannels.byId(watcher.channel()).flatMap(AwarenessChannel::seeThrough)));
    }
  }

  public static Optional<Vec3d> markerAt(
      final ClientWorld world, final WatcherRef ref, final float tickDelta) {
    return switch (ref) {
      case WatcherRef.EntityRef entity -> {
        final Entity found = world.getEntityById(entity.networkId());
        yield found == null
            ? Optional.empty()
            : Optional.of(
                found
                    .getLerpedPos(tickDelta)
                    .add(0.0, found.getHeight() + MarkerLook.HEAD_GAP, 0.0));
      }
      case WatcherRef.BlockRef block -> {
        final BlockState state = world.getBlockState(block.at());
        final Vec3d centre = Vec3d.ofCenter(block.at());
        final Direction facing = facing(state);
        yield Optional.of(
            centre.add(Vec3d.of(facing.getVector()).multiply(0.5 + MarkerLook.HEAD_GAP)));
      }
    };
  }

  private static Optional<Vec3d> eyesAt(final ClientWorld world, final WatcherRef ref) {
    return switch (ref) {
      case WatcherRef.EntityRef entity ->
          Optional.ofNullable(world.getEntityById(entity.networkId())).map(Entity::getEyePos);
      case WatcherRef.BlockRef block -> Optional.of(Vec3d.ofCenter(block.at()));
    };
  }

  private static Direction facing(final BlockState state) {
    if (state.contains(Properties.FACING)) {
      return state.get(Properties.FACING);
    }
    if (state.contains(Properties.HORIZONTAL_FACING)) {
      return state.get(Properties.HORIZONTAL_FACING);
    }
    return Direction.UP;
  }
}
