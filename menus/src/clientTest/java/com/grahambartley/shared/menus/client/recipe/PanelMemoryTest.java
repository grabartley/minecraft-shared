package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.id;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PanelMemoryTest {

  @TempDir private Path config;

  @Test
  void aPanelStartsOpen() {
    assertTrue(new PanelMemory(config).isOpen(id("bench")));
  }

  @Test
  void eachStationIsRememberedOnItsOwnAfterARestart() {
    final PanelMemory memory = new PanelMemory(config);
    memory.remember(id("bench"), false);
    memory.remember(id("forge"), true);

    final PanelMemory restarted = new PanelMemory(config);
    assertFalse(restarted.isOpen(id("bench")));
    assertTrue(restarted.isOpen(id("forge")));
    assertTrue(restarted.isOpen(id("loom")));
    restarted.remember(id("bench"), true);
    assertTrue(new PanelMemory(config).isOpen(id("bench")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "[]", "{ not json", "{\"test:bench\": \"closed\"}"})
  void aBrokenFileLeavesPanelsOpenAndIsReplaced(final String broken) throws IOException {
    final Path file = config.resolve("gb_menus/recipe_panels.json");
    Files.createDirectories(file.getParent());
    Files.writeString(file, broken);

    final PanelMemory memory = new PanelMemory(config);
    assertTrue(memory.isOpen(id("bench")));
    memory.remember(id("bench"), false);
    assertFalse(new PanelMemory(config).isOpen(id("bench")));
  }
}
