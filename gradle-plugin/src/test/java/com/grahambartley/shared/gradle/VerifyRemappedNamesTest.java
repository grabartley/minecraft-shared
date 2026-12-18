package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.GradleException;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyRemappedNamesTest {

  @TempDir Path folder;

  @Test
  void aRemappedJarPasses() throws IOException {
    VerifyRemappedNames task = task(jar("Lnet/minecraft/class_1528;"));

    assertDoesNotThrow(task::verify);
  }

  @Test
  void aNamedMinecraftClassFailsAndNamesWhatWasFound() throws IOException {
    VerifyRemappedNames task =
        task(jar("classValue=net/minecraft/entity/projectile/PersistentProjectileEntity"));

    GradleException error = assertThrows(GradleException.class, task::verify);
    assertTrue(
        error.getMessage().contains("net/minecraft/entity/projectile/PersistentProjectileEntity"),
        error.getMessage());
  }

  private Path jar(String classText) throws IOException {
    Path jar = folder.resolve("mod.jar");
    try (OutputStream file = Files.newOutputStream(jar);
        ZipOutputStream zip = new ZipOutputStream(file)) {
      zip.putNextEntry(new ZipEntry("com/example/mixin/ExampleMixin.class"));
      zip.write(classText.getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();
    }
    return jar;
  }

  private VerifyRemappedNames task(Path jar) {
    VerifyRemappedNames task =
        ProjectBuilder.builder()
            .withProjectDir(folder.resolve("project").toFile())
            .build()
            .getTasks()
            .register("verify", VerifyRemappedNames.class)
            .get();
    task.getJar().set(jar.toFile());
    return task;
  }
}
