package com.grahambartley.shared.skills.client.screen;

final class SkillScroll {

  static final double HALF_LIFE_TICKS = 0.6;
  static final double SETTLED = 0.25;

  private double target;
  private double shown;

  void by(final double amount, final int max) {
    to(target + amount, max);
  }

  void to(final double value, final int max) {
    target = Math.clamp(value, 0.0, max);
  }

  void jump(final double value, final int max) {
    to(value, max);
    shown = target;
  }

  void fit(final int max) {
    to(target, max);
    shown = Math.clamp(shown, 0.0, max);
  }

  void reveal(final int from, final int to, final int viewHeight, final int max) {
    if (from < target) {
      to(from, max);
    } else if (to > target + viewHeight) {
      to(to - viewHeight, max);
    }
  }

  void step(final float ticks) {
    shown =
        Math.abs(target - shown) < SETTLED
            ? target
            : target + (shown - target) * Math.pow(0.5, ticks / HALF_LIFE_TICKS);
  }

  int heading() {
    return (int) Math.round(target);
  }

  int shown() {
    return (int) Math.round(shown);
  }
}
