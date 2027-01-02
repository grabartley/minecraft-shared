package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.guns.api.GunsConfig;
import com.grahambartley.shared.guns.control.AimState;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.network.AimPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class ClientAim {

  private static AimState state = new AimState();
  private static boolean raising;

  private ClientAim() {}

  static void want(final boolean wanted) {
    if (wanted == state.wanted()) {
      return;
    }
    state.want(wanted);
    tell(wanted);
  }

  private static void tell(final boolean wanted) {
    if (ClientPlayNetworking.canSend(AimPayload.ID)) {
      ClientPlayNetworking.send(new AimPayload(wanted));
    }
  }

  static boolean wanted() {
    return state.wanted();
  }

  public static double share() {
    return state.share();
  }

  public static boolean blocksSprint() {
    return state.wanted()
        || raising
        || state.raised()
        || GunInput.holdsSprint(MinecraftClient.getInstance());
  }

  static boolean raising() {
    return state.raising();
  }

  static void tick(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    if (state.follow(player)) {
      tell(false);
    }
    if (player == null) {
      raising = false;
      return;
    }
    Aims.follow(player, state);
    if (state.wanted()
        && (!GunInput.controls(client) || !aimToggle() && !client.options.useKey.isPressed())) {
      want(false);
    }
    raising = player.isAlive() && state.advance(player);
  }

  static boolean aimToggle() {
    return ClientSettings.value(GunsConfig.AIM_TOGGLE);
  }

  static void reset() {
    state = new AimState();
    raising = false;
  }
}
