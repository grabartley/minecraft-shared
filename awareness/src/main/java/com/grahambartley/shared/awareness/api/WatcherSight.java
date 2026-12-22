package com.grahambartley.shared.awareness.api;

import java.util.List;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class WatcherSight {

  public static final double PATH_STEP = 0.25;
  public static final double FEET_LIFT = 0.1;

  private WatcherSight() {}

  public static boolean seeable(final PlayerEntity player) {
    return player.isAlive() && !player.isCreative() && !player.isSpectator();
  }

  public static Optional<Sighting> player(
      final AwarenessChannel channel,
      final Gaze gaze,
      final ViewCone cone,
      final PlayerEntity player,
      final double range) {
    if (!seeable(player)) {
      return Optional.empty();
    }
    for (final Vec3d point : List.of(player.getEyePos(), feet(player))) {
      final Optional<Sighting> seen = point(channel, player.getWorld(), gaze, cone, point, range);
      if (seen.isPresent()) {
        return seen;
      }
    }
    return Optional.empty();
  }

  public static Vec3d feet(final PlayerEntity player) {
    return player.getPos().add(0.0, FEET_LIFT, 0.0);
  }

  public static Optional<Sighting> point(
      final AwarenessChannel channel,
      final World world,
      final Gaze gaze,
      final ViewCone cone,
      final Vec3d point,
      final double range) {
    final double distance = gaze.eye().distanceTo(point);
    if (distance > range) {
      return Optional.empty();
    }
    final double yawOff = gaze.yawOffTo(point);
    if (!cone.contains(yawOff, gaze.pitchOffTo(point))) {
      return Optional.empty();
    }
    if (!channel.clearLine(world, gaze.eye(), point)) {
      return Optional.empty();
    }
    return Optional.of(new Sighting(point, distance, yawOff));
  }

  public static Optional<Sighting> path(
      final AwarenessChannel channel,
      final World world,
      final Gaze gaze,
      final ViewCone cone,
      final Vec3d from,
      final Vec3d to,
      final double range) {
    final double length = from.distanceTo(to);
    final int steps = Math.max(1, (int) Math.ceil(length / PATH_STEP));
    for (int step = 0; step <= steps; step++) {
      final Vec3d point = from.lerp(to, (double) step / steps);
      final Optional<Sighting> seen = point(channel, world, gaze, cone, point, range);
      if (seen.isPresent()) {
        return seen;
      }
    }
    return Optional.empty();
  }
}
