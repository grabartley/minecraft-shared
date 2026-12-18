package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifySideSafetyTest {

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
