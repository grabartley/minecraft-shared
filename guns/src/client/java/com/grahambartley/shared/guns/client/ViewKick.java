package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.rule.RecoilSettle;
import net.minecraft.entity.player.PlayerEntity;

public final class ViewKick {

  private static final RecoilSettle SETTLE = new RecoilSettle();

  private ViewKick() {}

  public static synchronized void kick(final float degrees, final int settleTicks) {
    SETTLE.kick(degrees, settleTicks);
  }

  public static synchronized void tick(final PlayerEntity player) {
    if (player == null) {
      reset();
      return;
    }
    final float change = SETTLE.pitchChange();
    if (change != 0.0F) {
      player.setPitch(player.getPitch() + change);
    }
  }

  public static synchronized void reset() {
    SETTLE.reset();
  }
}
