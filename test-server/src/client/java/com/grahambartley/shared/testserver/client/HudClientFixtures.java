package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.hud.client.api.FillRing;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

public final class HudClientFixtures implements ClientModInitializer {

  private static final float TICKS = 40.0F;

  private int held;

  @Override
  public void onInitializeClient() {
    ClientTickEvents.END_CLIENT_TICK.register(client -> held = holding(client) ? held + 1 : 0);
    HudRenderCallback.EVENT.register(
        (context, counter) -> {
          if (held > 0) {
            FillRing.CROSSHAIR.drawRoundCrosshair(context, held / TICKS);
          }
        });
  }

  private static boolean holding(final MinecraftClient client) {
    return client.player != null
        && client.options.useKey.isPressed()
        && client.player.getMainHandStack().isOf(Items.STICK);
  }
}
