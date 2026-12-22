package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.rule.RecoilKick;
import com.grahambartley.shared.guns.rule.RecoilSettle;
import net.minecraft.entity.player.PlayerEntity;

public final class ViewKick {

  private static final RecoilSettle SETTLE = new RecoilSettle();

  private ViewKick() {}

  public static synchronized void kick(final RecoilKick kick, final int settleTicks) {
    SETTLE.kick(kick, settleTicks);
  }

  public static synchronized void tick(final PlayerEntity player) {
    if (player == null) {
      reset();
      return;
    }
    final float pitch = SETTLE.pitchChange();
    final float yaw = SETTLE.yawChange();
    if (pitch != 0.0F) {
      player.setPitch(player.getPitch() + pitch);
    }
    if (yaw != 0.0F) {
      player.setYaw(player.getYaw() + yaw);
    }
  }

  public static synchronized void reset() {
    SETTLE.reset();
  }
}
