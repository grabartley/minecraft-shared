package com.grahambartley.shared.guns.client;

import net.minecraft.item.Item;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

final class CounterTrack {

  static final int POP_TICKS = 4;
  static final int QUIET_TICKS = 60;
  static final int FADE_TICKS = 15;
  static final float RESTING = 0.5F;

  record Held(Item gun, int slot) {}

  private static final int UNSEEN = -1;

  private final ReloadBar bar = new ReloadBar();

  @Nullable private Held held;
  private int loaded = UNSEEN;
  private int before;
  private int carried;
  private int pop;
  private int quiet;

  void step(final Held now, final int stepsLeft, final int stepTicks) {
    hold(now);
    bar.step(stepsLeft, stepTicks);
  }

  void tick(final Held now, final int nowLoaded, final int nowCarried) {
    bar.tick();
    hold(now);
    quiet = bar.active() || loaded != nowLoaded || carried != nowCarried ? 0 : quiet + 1;
    carried = nowCarried;
    if (loaded != UNSEEN && loaded != nowLoaded) {
      before = loaded;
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

  float attention(final float tickDelta) {
    final float faded = (quiet + tickDelta - QUIET_TICKS) / FADE_TICKS;
    return MathHelper.clampedLerp(1.0F, RESTING, faded);
  }

  int before() {
    return pop > 0 ? before : loaded;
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
