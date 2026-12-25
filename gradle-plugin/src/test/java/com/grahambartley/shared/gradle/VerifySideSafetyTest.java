package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gradle.api.GradleException;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifySideSafetyTest {

  private static final List<String> CLIENT_ONLY = List.of("net.minecraft.client.");

  @TempDir Path folder;

  @Test
  void cleanSourcesPass() throws IOException {
    VerifySideSafety task =
        task(source("Clean.java", "class Clean { net.minecraft.item.Item item; }"));

    assertDoesNotThrow(task::verify);
  }

  @Test
  void aClientReferenceFailsAndNamesTheFile() throws IOException {
    Path source = source("Bad.java", "class Bad { net.minecraft.client.MinecraftClient client; }");

    GradleException error = assertThrows(GradleException.class, task(source)::verify);
    assertTrue(error.getMessage().contains(source.toString()), error.getMessage());
    assertTrue(error.getMessage().contains("net.minecraft.client."), error.getMessage());
  }

  @Test
  void sourcesWithoutClientReferencesPass() {
    assertEquals(
        List.of(),
        VerifySideSafety.violations(
            Map.of("Common.java", "import net.minecraft.server.MinecraftServer;"), CLIENT_ONLY));
  }

  @Test
  void eachSourceThatReachesClientCodeIsNamed() {
    assertEquals(
        List.of(
            "a/Alpha.java: contains 'net.minecraft.client.'",
            "b/Beta.java: contains 'net.minecraft.client.'"),
        VerifySideSafety.violations(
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
        VerifySideSafety.violations(
            Map.of("A.java", "net.minecraft.client.X; ClientOnly.run();"),
            List.of("net.minecraft.client.", "ClientOnly")));
  }

  @Test
  void noReferencesMeansNothingToReport() {
    assertEquals(
        List.of(),
        VerifySideSafety.violations(Map.of("A.java", "net.minecraft.client.X;"), List.of()));
  }

  private Path source(String name, String text) throws IOException {
    Path source = folder.resolve(name);
    Files.writeString(source, text);
    return source;
  }

  private VerifySideSafety task(Path source) {
    VerifySideSafety task =
        ProjectBuilder.builder()
            .withProjectDir(folder.resolve("project").toFile())
            .build()
            .getTasks()
            .register("verify", VerifySideSafety.class)
            .get();
    task.getSources().from(source.toFile());
    task.getClientOnlyReferences().set(List.of("net.minecraft.client."));
    return task;
  }
}
