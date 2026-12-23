package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.power.Cooldown;
import net.minecraft.SharedConstants;

record SlotSweep(int rows, int seconds) {

  static final SlotSweep READY = new SlotSweep(0, 0);

  static SlotSweep of(final Cooldown cooldown, final long now) {
    final int ticks = cooldown.ticksLeft(now);
    return ticks == 0
        ? READY
        : new SlotSweep(
            Math.max(1, Math.round(PowerBarLook.ICON_SIZE * cooldown.share(now))),
            Math.ceilDiv(ticks, SharedConstants.TICKS_PER_SECOND));
  }

  boolean ready() {
    return seconds == 0;
  }

  int top() {
    return PowerBarLook.ICON_SIZE - rows;
  }
}
