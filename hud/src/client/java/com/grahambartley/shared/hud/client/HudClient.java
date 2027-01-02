package com.grahambartley.shared.hud.client;

import com.grahambartley.shared.hud.client.stinger.StingerHud;
import net.fabricmc.api.ClientModInitializer;

public final class HudClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    StingerHud.register();
  }
}
