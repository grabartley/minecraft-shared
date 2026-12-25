package com.grahambartley.shared.guns.client.api;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.guns.client.GunKeys;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class GunConditions {

  private static final Condition NOTHING_TO_RELOAD =
      new GunKeys.HoldingGunWhen(GunConditions::hasNothingToReload);

  private GunConditions() {}

  public static Condition nothingToReload() {
    return NOTHING_TO_RELOAD;
  }

  private static boolean hasNothingToReload() {
    final ClientPlayerEntity player = MinecraftClient.getInstance().player;
    return player != null && !KeyedReloads.hasRoom(player);
  }
}
