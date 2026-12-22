package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.guns.data.GunClip;
import java.util.Optional;

final class ActionRule {

  private static final int SETTLE = 3;

  private ActionRule() {}

  static boolean interrupts(final GunClip next, final Optional<GunClip> running) {
    return !givesWay(next) || running.filter(ActionRule::takesTime).isEmpty();
  }

  static ClipPlay timed(final GunClip action, final ClipPlay play) {
    return switch (action) {
      case HIP_FIRE, AIMED_FIRE, DRY_CLICK, JAM ->
          play.blending(ClipPlay.MIN_BLEND, SETTLE).followingLook();
      case BASH -> play.blending(ClipPlay.MIN_BLEND, SETTLE);
      default -> play;
    };
  }

  private static boolean givesWay(final GunClip action) {
    return switch (action) {
      case DRY_CLICK, INSPECT, BASH -> true;
      default -> false;
    };
  }

  private static boolean takesTime(final GunClip action) {
    return switch (action) {
      case PARTIAL_RELOAD, EMPTY_RELOAD, CLEAR, CLEAN -> true;
      default -> false;
    };
  }
}
