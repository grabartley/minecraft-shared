package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.awareness.api.AwarenessConfig;
import com.grahambartley.shared.config.client.api.ConfigScreens;
import com.grahambartley.shared.gore.client.api.GoreConfig;
import com.grahambartley.shared.guns.api.GunsConfig;
import com.grahambartley.shared.testserver.config.ConfigFixtures;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;

public final class ConfigClientFixtures implements ClientModInitializer {

  private static final String COMMAND = "testsettings";

  @Override
  public void onInitializeClient() {
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registries) ->
            dispatcher.register(
                ClientCommandManager.literal(COMMAND)
                    .executes(
                        context -> {
                          openOnceChatHasClosed(context.getSource().getClient());
                          return 1;
                        })));
  }

  private static void openOnceChatHasClosed(final MinecraftClient client) {
    client.send(
        () ->
            client.setScreen(
                ConfigScreens.create(
                    ConfigFixtures.SPEC,
                    null,
                    GunsConfig.SPEC,
                    AwarenessConfig.SPEC,
                    GoreConfig.SPEC)));
  }
}
