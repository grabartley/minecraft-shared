package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.testserver.menus.MenusFixtures;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public final class MenusClientFixtures implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    HandledScreens.register(MenusFixtures.BENCH_SCREEN, BenchScreen::new);
  }
}
