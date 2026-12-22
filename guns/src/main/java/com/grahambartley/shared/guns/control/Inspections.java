package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.item.HeldGuns;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class Inspections {

  private Inspections() {}

  public static boolean inspect(final ServerPlayerEntity player) {
    if (!HeldGuns.inMainHand(player) || player.isSpectator()) {
      return false;
    }
    GunEvents.CUE.invoker().cued(player, Hand.MAIN_HAND, GunEvents.INSPECT);
    return true;
  }
}
