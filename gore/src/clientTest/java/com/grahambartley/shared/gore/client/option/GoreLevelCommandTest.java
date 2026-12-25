package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.gore.client.api.GoreConfig;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

class GoreLevelCommandTest {

  private final List<Text> feedback = new ArrayList<>();
  private final List<Text> errors = new ArrayList<>();
  private final CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
  private FabricClientCommandSource source;

  @BeforeEach
  void setUp() {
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
                  if (method.getName().equals("sendError")) {
                    errors.add((Text) args[0]);
                  }
                  return null;
                });
  }

  @AfterEach
  void full() {
    GoreLevelStore.changed(GoreLevel.FULL);
  }

  private int run(final GoreLevel level, final Optional<Text> refusal)
      throws CommandSyntaxException {
    try (MockedStatic<ClientSettings> settings = mockStatic(ClientSettings.class)) {
      settings.when(() -> ClientSettings.set(GoreConfig.LEVEL, level)).thenReturn(refusal);
      return dispatcher.execute(GoreLevelCommand.NAME + " " + level.id(), source);
    }
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(GoreLevel.class)
  @DisplayName("the command sets the level and says so")
  void sets(final GoreLevel level) throws CommandSyntaxException {
    assertEquals(1, run(level, Optional.empty()));
    assertEquals(
        List.of(Text.translatable(GoreLevelCommand.SET, Text.translatable(level.translationKey()))),
        feedback);
    assertEquals(List.of(), errors);
  }

  @Test
  @DisplayName("a level that could not be kept is an error and is not reported as set")
  void refused() throws CommandSyntaxException {
    final Text reason = Text.literal("no");
    assertEquals(0, run(GoreLevel.OFF, Optional.of(reason)));
    assertEquals(List.of(reason), errors);
    assertEquals(List.of(), feedback);
  }

  @Test
  @DisplayName("the bare command shows the level in use and changes nothing")
  void shows() throws CommandSyntaxException {
    GoreLevelStore.changed(GoreLevel.REDUCED);
    dispatcher.execute(GoreLevelCommand.NAME, source);
    assertEquals(GoreLevel.REDUCED, GoreOptions.level());
    assertEquals(
        List.of(
            Text.translatable(
                GoreLevelCommand.CURRENT, Text.translatable(GoreLevel.REDUCED.translationKey()))),
        feedback);
  }
}
