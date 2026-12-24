package com.grahambartley.shared.grapple.pull;

import java.util.List;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public record LedgeRoute(Vec3d standing, Direction side, double bodyWidth) implements PullRoute {

  static final double CLEARANCE = 0.5;
  static final double FASTEST = 3.9;
  static final double SETTLING_DISTANCE = 0.3;
  static final int TICKS_TO_SLOW_DOWN = 120;
  private static final double HALF_A_BLOCK = 0.5;
  private static final double RISING_ROOM = 0.2;
  private static final double SWINGING_ROOM = 0.7;

  public boolean isOpenTo(final Vec3d feet) {
    return isAboveEdge(feet) || isFacing(feet);
  }

  public boolean isFacing(final Vec3d feet) {
    return distanceOut(feet) > HALF_A_BLOCK;
  }

  public Vec3d inFront() {
    return outBy(standing, touching() + RISING_ROOM);
  }

  @Override
  public double distanceFrom(final Puller puller) {
    double distance = 0.0;
    Vec3d from = puller.feet();
    for (final Vec3d next : wayFrom(from)) {
      distance += from.distanceTo(next);
      from = next;
    }
    return distance;
  }

  @Override
  public int legsFrom(final Puller puller) {
    return wayFrom(puller.feet()).size();
  }

  @Override
  public int idleTicksAllowed(final Puller puller) {
    return PullProgress.IDLE_TICKS_LIMIT + puller.ticksSeenLate();
  }

  @Override
  public boolean reaches(final Puller puller, final double speed) {
    return isAboveEdge(puller.feet())
        && puller.feet().distanceTo(standing)
            <= Math.max(SETTLING_DISTANCE, Math.min(FASTEST, speed));
  }

  @Override
  public Vec3d velocity(final Puller puller, final double speed) {
    if (speed <= 0.0) {
      return Vec3d.ZERO;
    }
    final Vec3d ahead = wayFrom(puller.feet()).getFirst().subtract(puller.feet());
    final double toSlowFor = isUnderneath(puller.feet()) ? ahead.length() : distanceFrom(puller);
    return ahead
        .normalize()
        .multiply(Math.min(Math.min(FASTEST, speed), toSlowFor / (Math.E * puller.lagTicks())));
  }

  @Override
  public int ticksAllowed(final Puller puller, final double topSpeed, final double acceleration) {
    return PullSpeed.ticksAllowed(distanceFrom(puller), Math.min(FASTEST, topSpeed), acceleration)
        + TICKS_TO_SLOW_DOWN;
  }

  private List<Vec3d> wayFrom(final Vec3d feet) {
    if (isAboveEdge(feet)) {
      return List.of(standing);
    }
    if (!isFacing(feet)) {
      return List.of(standing.add(0.0, CLEARANCE, 0.0), standing);
    }
    final Vec3d overEdge = inFront().add(0.0, CLEARANCE, 0.0);
    return isUnderneath(feet)
        ? List.of(outBy(feet, touching() + SWINGING_ROOM - distanceOut(feet)), overEdge, standing)
        : List.of(overEdge, standing);
  }

  private double distanceOut(final Vec3d feet) {
    return feet.subtract(standing).dotProduct(Vec3d.of(side.getVector()));
  }

  private boolean isAboveEdge(final Vec3d feet) {
    return feet.getY() >= standing.getY();
  }

  private boolean isUnderneath(final Vec3d feet) {
    return !isAboveEdge(feet) && isFacing(feet) && distanceOut(feet) < touching();
  }

  private double touching() {
    return HALF_A_BLOCK + bodyWidth / 2.0;
  }

  private Vec3d outBy(final Vec3d from, final double distance) {
    return from.add(Vec3d.of(side.getVector()).multiply(distance));
  }
}
