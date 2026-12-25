package com.grahambartley.shared.grapple.pull;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrapplePull;
import java.util.function.BooleanSupplier;
import net.minecraft.util.math.Vec3d;

public record PullSession(
    GrapplePull pull,
    PullRoute route,
    int remainingTicks,
    int pulledTicks,
    PullProgress progress,
    Answer answer,
    boolean sneaking) {

  public static PullSession beginning(
      final GrapplePull pull, final PullRoute route, final Puller puller, final boolean sneaking) {
    return new PullSession(
        pull,
        route,
        route.ticksAllowed(puller, pull.topSpeed(), pull.acceleration()),
        0,
        PullProgress.startingAt(route.distanceFrom(puller), route.legsFrom(puller)),
        Answer.awaitedFrom(puller.feet()),
        sneaking);
  }

  public Step step(final Puller puller, final Surroundings around) {
    if (!around.sameDimension()) {
      return new Step.Over(GrappleEnding.CHANGED_DIMENSION);
    }
    if (!around.targetHolds()) {
      return new Step.Over(GrappleEnding.TARGET_GONE);
    }
    if (around.sneaking() && !sneaking) {
      return new Step.Over(GrappleEnding.SNEAKED);
    }
    final double speed = PullSpeed.at(pulledTicks, pull.topSpeed(), pull.acceleration());
    if (route.reaches(puller, speed) && around.clearToLand().getAsBoolean()) {
      return new Step.Over(GrappleEnding.ARRIVED);
    }
    final double distance = route.distanceFrom(puller);
    final Answer answered = pulledTicks == 0 ? answer : answer.at(puller.feet());
    final PullSession pulled =
        new PullSession(
            pull,
            route,
            remainingTicks - 1,
            pulledTicks + 1,
            progress.closedTo(distance, route.legsFrom(puller)),
            answered,
            around.sneaking());
    if (pulled.remainingTicks <= 0) {
      return new Step.Over(GrappleEnding.OUT_OF_TIME);
    }
    final Puller answering = puller.answeringIn(answered.ticks());
    if (pulled.progress.hasStoppedFor(
        route.idleTicksAllowed(answered.seen() ? answering : puller))) {
      return new Step.Over(GrappleEnding.BLOCKED);
    }
    return new Step.Onward(pulled, route.velocity(answering, speed));
  }

  public record Answer(Vec3d lastSeenAt, int ticks, boolean seen) {

    private static final double STILL = 1.0e-4;

    public static Answer awaitedFrom(final Vec3d feet) {
      return new Answer(feet, 0, false);
    }

    public Answer at(final Vec3d feet) {
      return seen ? this : new Answer(feet, ticks + 1, isPulled(feet.subtract(lastSeenAt)));
    }

    private static boolean isPulled(final Vec3d moved) {
      return moved.getY() > STILL || moved.horizontalLength() > STILL;
    }
  }

  public sealed interface Step {

    record Onward(PullSession session, Vec3d velocity) implements Step {}

    record Over(GrappleEnding ending) implements Step {}
  }

  public record Surroundings(
      boolean sameDimension, boolean targetHolds, boolean sneaking, BooleanSupplier clearToLand) {}
}
