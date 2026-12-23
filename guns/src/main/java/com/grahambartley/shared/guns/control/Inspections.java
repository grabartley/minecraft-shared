package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.item.HeldGuns;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class Inspections {

  private Inspections() {}

  public static boolean inspect(final ServerPlayerEntity player) {
    if (!HeldGuns.inMainHand(player)
        || player.isSpectator()
        || !GunEvents.MAY_HANDLE
            .invoker()
            .mayHandle(player, player.getMainHandStack(), GunEvents.Handling.INSPECT)) {
      return false;
    }
    HeldGuns.main(player)
        .ifPresent(gun -> GunActions.play(player, Hand.MAIN_HAND, gun.spec(), GunClip.INSPECT));
    GunEvents.CUE.invoker().cued(player, Hand.MAIN_HAND, GunEvents.INSPECT);
    return true;
  }
}
