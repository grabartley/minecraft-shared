package com.grahambartley.shared.grapple.pull;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrapplePull;

public record PullSession(
    GrapplePull pull,
    PullRoute route,
    int remainingTicks,
    int pulledTicks,
    PullProgress progress,
    PullAnswer answer,
    boolean sneaking) {

  public static PullSession beginning(
      final GrapplePull pull, final PullRoute route, final Puller puller, final boolean sneaking) {
    return new PullSession(
        pull,
        route,
        route.ticksAllowed(puller, pull.topSpeed(), pull.acceleration()),
        0,
        PullProgress.startingAt(route.distanceFrom(puller), route.legsFrom(puller)),
        PullAnswer.awaitedFrom(puller.feet()),
        sneaking);
  }

  public PullStep step(final Puller puller, final Surroundings around) {
    if (!around.sameDimension()) {
      return new PullStep.Over(GrappleEnding.CHANGED_DIMENSION);
    }
    if (!around.targetHolds()) {
      return new PullStep.Over(GrappleEnding.TARGET_GONE);
    }
    if (around.sneaking() && !sneaking) {
      return new PullStep.Over(GrappleEnding.SNEAKED);
    }
    final double speed = PullSpeed.at(pulledTicks, pull.topSpeed(), pull.acceleration());
    if (route.reaches(puller, speed) && around.clearToLand().getAsBoolean()) {
      return new PullStep.Over(GrappleEnding.ARRIVED);
    }
    final double distance = route.distanceFrom(puller);
    final PullAnswer answered = pulledTicks == 0 ? answer : answer.at(puller.feet());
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
      return new PullStep.Over(GrappleEnding.OUT_OF_TIME);
    }
    final Puller answering = puller.answeringIn(answered.ticks());
    if (pulled.progress.hasStoppedFor(
        route.idleTicksAllowed(answered.seen() ? answering : puller))) {
      return new PullStep.Over(GrappleEnding.BLOCKED);
    }
    return new PullStep.Onward(pulled, route.velocity(answering, speed));
  }
}
