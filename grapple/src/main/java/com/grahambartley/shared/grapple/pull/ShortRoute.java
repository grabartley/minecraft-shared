package com.grahambartley.shared.grapple.pull;

import net.minecraft.util.math.Vec3d;

public record ShortRoute(Vec3d target) implements PullRoute {

  public static final double ARRIVAL_DISTANCE = 1.75;
  public static final double DESCENT_SPEED_CAP = 0.6;

  @Override
  public double distanceFrom(final Puller puller) {
    return puller.middle().distanceTo(target);
  }

  @Override
  public int legsFrom(final Puller puller) {
    return 1;
  }

  @Override
  public int idleTicksAllowed(final Puller puller) {
    return PullProgress.IDLE_TICKS_LIMIT;
  }

  @Override
  public boolean reaches(final Puller puller, final double speed) {
    return distanceFrom(puller) <= ARRIVAL_DISTANCE;
  }

  @Override
  public Vec3d velocity(final Puller puller, final double speed) {
    if (speed <= 0.0 || reaches(puller, speed)) {
      return Vec3d.ZERO;
    }
    return puller.carriedAt(
        target.subtract(puller.middle()).normalize().multiply(capped(puller, speed)));
  }

  @Override
  public int ticksAllowed(final Puller puller, final double topSpeed, final double acceleration) {
    return PullSpeed.ticksAllowed(
        distanceFrom(puller) - ARRIVAL_DISTANCE, capped(puller, topSpeed), acceleration);
  }

  private double capped(final Puller puller, final double speed) {
    return target.getY() < puller.middle().getY() ? Math.min(speed, DESCENT_SPEED_CAP) : speed;
  }
}
