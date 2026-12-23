package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.rule.Shake;
import java.util.List;
import java.util.stream.Stream;

final class ShakeTrack {

  static final double PITCH_SPEED = 2.6;
  static final double ROLL_SPEED = 3.7;
  static final double ROLL_SHARE = 0.6;

  record Turn(float pitch, float roll) {

    static final Turn NONE = new Turn(0.0F, 0.0F);
  }

  private record Running(Shake shake, int age) {

    double strength(final float tickDelta) {
      return shake.degrees() * Math.clamp(1.0 - (age + tickDelta) / shake.ticks(), 0.0, 1.0);
    }
  }

  private List<Running> running = List.of();
  private int time;

  void add(final Shake shake) {
    if (!shake.still() && shake.ticks() > 0) {
      running = Stream.concat(running.stream(), Stream.of(new Running(shake, 0))).toList();
    }
  }

  void tick() {
    time = running.isEmpty() ? 0 : time + 1;
    running =
        running.stream()
            .map(shaking -> new Running(shaking.shake(), shaking.age() + 1))
            .filter(shaking -> shaking.age() < shaking.shake().ticks())
            .toList();
  }

  void reset() {
    running = List.of();
    time = 0;
  }

  double strength(final float tickDelta) {
    return Math.min(
        Shake.MOST, running.stream().mapToDouble(shaking -> shaking.strength(tickDelta)).sum());
  }

  Turn turn(final float tickDelta, final double scale) {
    final double degrees = strength(tickDelta) * scale;
    if (degrees <= 0.0) {
      return Turn.NONE;
    }
    final double at = time + tickDelta;
    return new Turn(
        (float) (degrees * Math.cos(at * PITCH_SPEED)),
        (float) (degrees * ROLL_SHARE * Math.sin(at * ROLL_SPEED)));
  }
}
