package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.Translations;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GoreLevelCommandTest {

  @TempDir Path config;

  private final List<Text> feedback = new ArrayList<>();
  private final CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
  private FabricClientCommandSource source;

  @BeforeEach
  void setUp() {
    GoreLevelStore.load(config);
    GoreLevelCommand.register(dispatcher);
    source =
        (FabricClientCommandSource)
            Proxy.newProxyInstance(
                FabricClientCommandSource.class.getClassLoader(),
                new Class<?>[] {FabricClientCommandSource.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("sendFeedback")) {
                    feedback.add((Text) args[0]);
                  }
                  return null;
                });
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(GoreLevel.class)
  @DisplayName("the command sets the level, keeps it and says so")
  void sets(final GoreLevel level) throws CommandSyntaxException {
    dispatcher.execute(GoreLevelCommand.NAME + " " + level.id(), source);
    assertEquals(level, GoreOptions.level());
    assertEquals(level, GoreOptionsFile.load(config, List.of()));
    assertEquals(
        List.of(Text.translatable(GoreLevelCommand.SET, Text.translatable(level.translationKey()))),
        feedback);
  }

  @Test
  @DisplayName("both replies have their text in every language")
  void replies() throws IOException {
    Translations.assertEverywhere(GoreLevelCommand.CURRENT);
    Translations.assertEverywhere(GoreLevelCommand.SET);
  }

  @Test
  @DisplayName("the bare command shows the level in use and changes nothing")
  void shows() throws CommandSyntaxException {
    GoreOptions.set(GoreLevel.REDUCED);
    dispatcher.execute(GoreLevelCommand.NAME, source);
    assertEquals(GoreLevel.REDUCED, GoreOptions.level());
    assertEquals(
        List.of(
            Text.translatable(
                GoreLevelCommand.CURRENT, Text.translatable(GoreLevel.REDUCED.translationKey()))),
        feedback);
  }
}
