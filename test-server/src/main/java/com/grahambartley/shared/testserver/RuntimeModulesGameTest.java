package com.grahambartley.shared.testserver;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class RuntimeModulesGameTest implements FabricGameTest {

  private static final String TEST_SERVER_MOD_ID = "grahambartley_test_server";
  private static final String RUNTIME_MOD_IDS_PROPERTY = "shared.runtimeModIds";

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void everyRuntimeModuleLoadsAtTheLibraryVersion(TestContext context) {
    List<String> runtimeModIds = runtimeModIds();
    context.assertFalse(
        runtimeModIds.isEmpty(), RUNTIME_MOD_IDS_PROPERTY + " names no runtime modules");
    String libraryVersion = versionOf(TEST_SERVER_MOD_ID).orElseThrow();
    for (String modId : runtimeModIds) {
      Optional<String> version = versionOf(modId);
      context.assertTrue(version.isPresent(), modId + " is not loaded on the server");
      context.assertTrue(
          version.get().equals(libraryVersion),
          modId + " loaded at " + version.get() + ", not the library version " + libraryVersion);
    }
    context.complete();
  }

  private static List<String> runtimeModIds() {
    String property = System.getProperty(RUNTIME_MOD_IDS_PROPERTY, "");
    return Arrays.stream(property.split(",")).filter(id -> !id.isBlank()).toList();
  }

  private static Optional<String> versionOf(String modId) {
    return FabricLoader.getInstance()
        .getModContainer(modId)
        .map(ModContainer::getMetadata)
        .map(metadata -> metadata.getVersion().getFriendlyString());
  }
}
