package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SideSafetyTest {

  private static final List<String> CLIENT_ONLY = List.of("net.minecraft.client.");

  @Test
  void sourcesWithoutClientReferencesPass() {
    assertEquals(
        List.of(),
        SideSafety.violations(
            Map.of("Common.java", "import net.minecraft.server.MinecraftServer;"), CLIENT_ONLY));
  }

  @Test
  void eachSourceThatReachesClientCodeIsNamed() {
    assertEquals(
        List.of(
            "a/Alpha.java: contains 'net.minecraft.client.'",
            "b/Beta.java: contains 'net.minecraft.client.'"),
        SideSafety.violations(
            Map.of(
                "b/Beta.java", "net.minecraft.client.MinecraftClient.getInstance();",
                "a/Alpha.java", "import net.minecraft.client.gui.screen.Screen;",
                "c/Gamma.java", "class Gamma {}"),
            CLIENT_ONLY));
  }

  @Test
  void everyMatchingReferenceIsReported() {
    assertEquals(
        List.of("A.java: contains 'net.minecraft.client.'", "A.java: contains 'ClientOnly'"),
        SideSafety.violations(
            Map.of("A.java", "net.minecraft.client.X; ClientOnly.run();"),
            List.of("net.minecraft.client.", "ClientOnly")));
  }

  @Test
  void noReferencesMeansNothingToReport() {
    assertEquals(
        List.of(), SideSafety.violations(Map.of("A.java", "net.minecraft.client.X;"), List.of()));
  }
}
