package com.grahambartley.shared.grapple.pull;

import net.minecraft.util.math.Vec3d;

public record LedgeRoute(Vec3d standing) implements PullRoute {

  static final double CLEARANCE = 0.5;
  static final double STAND_OFF = 1.0;
  static final double SETTLING_DISTANCE = 0.3;
  static final int TICKS_TO_SLOW_DOWN = 120;

  @Override
  public double distanceFrom(final Puller puller) {
    final Vec3d next = nextPoint(puller);
    return puller.feet().distanceTo(next) + next.distanceTo(standing);
  }

  @Override
  public boolean reaches(final Puller puller, final double speed) {
    return isAboveEdge(puller)
        && puller.feet().distanceTo(standing) <= Math.max(SETTLING_DISTANCE, speed);
  }

  @Override
  public Vec3d velocity(final Puller puller, final double speed) {
    if (speed <= 0.0) {
      return Vec3d.ZERO;
    }
    final Vec3d ahead = nextPoint(puller).subtract(puller.feet());
    return ahead
        .normalize()
        .multiply(Math.min(speed, distanceFrom(puller) / (Math.E * puller.lagTicks())));
  }

  @Override
  public int ticksAllowed(final Puller puller, final double topSpeed, final double acceleration) {
    return PullSpeed.ticksAllowed(distanceFrom(puller), topSpeed, acceleration)
        + TICKS_TO_SLOW_DOWN;
  }

  private boolean isAboveEdge(final Puller puller) {
    return puller.feet().getY() >= standing.getY();
  }

  private Vec3d nextPoint(final Puller puller) {
    if (isAboveEdge(puller)) {
      return standing;
    }
    final Vec3d back = puller.feet().subtract(standing).multiply(1.0, 0.0, 1.0);
    return standing
        .add(back.normalize().multiply(Math.min(STAND_OFF, back.length())))
        .add(0.0, CLEARANCE, 0.0);
  }
}
