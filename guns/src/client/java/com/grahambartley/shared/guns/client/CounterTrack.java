package com.grahambartley.shared.guns.client;

import net.minecraft.item.Item;
import org.jetbrains.annotations.Nullable;

final class CounterTrack {

  static final int POP_TICKS = 4;

  record Held(Item gun, int slot) {}

  private static final int UNSEEN = -1;

  private final ReloadBar bar = new ReloadBar();

  @Nullable private Held held;
  private int loaded = UNSEEN;
  private int pop;

  void step(final Held now, final int stepsLeft, final int stepTicks) {
    hold(now);
    bar.step(stepsLeft, stepTicks);
  }

  void tick(final Held now, final int nowLoaded) {
    bar.tick();
    hold(now);
    if (loaded != UNSEEN && loaded != nowLoaded) {
      pop = POP_TICKS;
    } else if (pop > 0) {
      pop--;
    }
    loaded = nowLoaded;
  }

  void endReload() {
    bar.end();
  }

  void reset() {
    hold(null);
  }

  boolean reloading() {
    return bar.active();
  }

  float reloaded(final float tickDelta) {
    return bar.share(tickDelta);
  }

  float pop(final float tickDelta) {
    return Math.max(0.0F, pop - tickDelta) / POP_TICKS;
  }

  private void hold(@Nullable final Held now) {
    if (now == null || !now.equals(held)) {
      bar.end();
      pop = 0;
      loaded = UNSEEN;
      held = now;
    }
  }
}
