package com.grahambartley.shared.hud.client.stinger;

import com.grahambartley.shared.hud.client.api.Ribbon;
import com.grahambartley.shared.hud.client.api.Stinger;

record StingerMotion(Stinger stinger, double seconds) {

  private static final double RIBBON_SECONDS = 0.3;
  private static final double TEXT_SHOWS_FROM = 0.8;
  private static final double ITEMS_SECONDS = 0.25;
  private static final double FADE_SECONDS = 0.4;
  private static final double POP = 1.7;

  boolean shows(final Stinger.Layer layer) {
    return seconds >= layer.from() && seconds < layer.until();
  }

  double ribbonOpen(final Ribbon ribbon) {
    final double left = 1.0 - share(seconds - ribbon.from(), RIBBON_SECONDS);
    return 1.0 - left * left * left;
  }

  double textOpacity(final Ribbon ribbon) {
    return share(ribbonOpen(ribbon) - TEXT_SHOWS_FROM, 1.0 - TEXT_SHOWS_FROM) * opacity();
  }

  double itemScale() {
    final double left = share(seconds - stinger.itemsFrom(), ITEMS_SECONDS) - 1.0;
    final double popped = 1.0 + (POP + 1.0) * left * left * left + POP * left * left;
    return Math.max(0.0, popped) * opacity();
  }

  double opacity() {
    return share(stinger.seconds() - seconds, FADE_SECONDS);
  }

  private static double share(final double passed, final double whole) {
    return Math.clamp(passed / whole, 0.0, 1.0);
  }
}
