package com.grahambartley.shared.guns.client;

import net.minecraft.entity.player.PlayerEntity;

public final class ViewKick {

  private static float pending;
  private static float owed;
  private static float step;

  private ViewKick() {}

  public static synchronized void kick(final float degrees, final int settleTicks) {
    pending += degrees;
    owed += degrees;
    step = settleTicks > 0 ? owed / settleTicks : owed;
  }

  public static synchronized void tick(final PlayerEntity player) {
    if (player == null) {
      reset();
      return;
    }
    if (pending > 0.0F) {
      player.setPitch(player.getPitch() - pending);
      pending = 0.0F;
      return;
    }
    if (owed <= 0.0F) {
      return;
    }
    final float back = Math.min(step, owed);
    player.setPitch(player.getPitch() + back);
    owed -= back;
  }

  public static synchronized void reset() {
    pending = 0.0F;
    owed = 0.0F;
    step = 0.0F;
  }
}
