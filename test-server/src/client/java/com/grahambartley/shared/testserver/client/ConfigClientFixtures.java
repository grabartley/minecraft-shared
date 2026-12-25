package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.awareness.api.AwarenessConfig;
import com.grahambartley.shared.config.client.api.ConfigScreens;
import com.grahambartley.shared.config.client.api.RuntimeOptions;
import com.grahambartley.shared.config.client.api.ScreenLink;
import com.grahambartley.shared.gore.client.api.GoreConfig;
import com.grahambartley.shared.guns.api.GunsConfig;
import com.grahambartley.shared.testserver.config.ConfigFixtures;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;

public final class ConfigClientFixtures implements ClientModInitializer {

  private static final String COMMAND = "testsettings";

  @Override
  public void onInitializeClient() {
    ScreenLink.register(
        ConfigFixtures.SPEC,
        "config.gb_test_server.language",
        parent -> {
          final MinecraftClient client = MinecraftClient.getInstance();
          return new LanguageOptionsScreen(parent, client.options, client.getLanguageManager());
        });
    RuntimeOptions.register(ConfigFixtures.SPEAKER, () -> List.of("Desk Speakers", "Headphones"));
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
                    ConfigFixtures.KEYS_SPEC,
                    GunsConfig.SPEC,
                    AwarenessConfig.SPEC,
                    GoreConfig.SPEC)));
  }
}
