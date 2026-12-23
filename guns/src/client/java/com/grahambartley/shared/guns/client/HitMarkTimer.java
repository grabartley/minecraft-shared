package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.rule.HitMark;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

final class HitMarkTimer {

  static final int SHOWN_TICKS = 6;

  private record Showing(HitMark mark, ShownTime time) {}

  @Nullable private Showing showing;

  void show(final HitMark next) {
    if (showing == null || next.compareTo(showing.mark()) >= 0) {
      showing = new Showing(next, new ShownTime(SHOWN_TICKS));
    }
  }

  void tick() {
    if (showing != null) {
      showing.time().tick();
      if (showing.time().over(0.0F)) {
        reset();
      }
    }
  }

  void reset() {
    showing = null;
  }

  Optional<HitMark> shown(final float tickDelta) {
    if (showing == null) {
      return Optional.empty();
    }
    showing.time().see(tickDelta);
    return showing.time().over(tickDelta) ? Optional.empty() : Optional.of(showing.mark());
  }
}
