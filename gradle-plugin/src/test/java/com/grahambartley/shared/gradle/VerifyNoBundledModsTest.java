package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.GradleException;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyNoBundledModsTest {

  @TempDir Path folder;

  @Test
  void aJarWithOnlyItsOwnCodePasses() throws IOException {
    VerifyNoBundledMods task = task(jar("com/example/Example.class"));

    assertDoesNotThrow(task::verify);
  }

  @Test
  void aBundledModFailsAndNamesWhatWasFound() throws IOException {
    VerifyNoBundledMods task = task(jar("mezz/jei/api/IModPlugin.class"));

    GradleException error = assertThrows(GradleException.class, task::verify);
    assertTrue(error.getMessage().contains("mezz/jei/api/IModPlugin.class"), error.getMessage());
  }

  private Path jar(String entry) throws IOException {
    Path jar = folder.resolve("mod.jar");
    try (OutputStream file = Files.newOutputStream(jar);
        ZipOutputStream zip = new ZipOutputStream(file)) {
      zip.putNextEntry(new ZipEntry(entry));
      zip.closeEntry();
    }
    return jar;
  }

  private VerifyNoBundledMods task(Path jar) {
    VerifyNoBundledMods task =
        ProjectBuilder.builder()
            .withProjectDir(folder.resolve("project").toFile())
            .build()
            .getTasks()
            .register("verify", VerifyNoBundledMods.class)
            .get();
    task.getJar().set(jar.toFile());
    task.getPackages().set(List.of("mezz/jei/"));
    task.getModIds().set(List.of("jei"));
    return task;
  }
}
