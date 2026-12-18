package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "It only checks its inputs and writes no output")
public abstract class VerifyNoBundledMods extends DefaultTask {

  @InputFile
  @PathSensitive(PathSensitivity.NONE)
  public abstract RegularFileProperty getJar();

  @Input
  public abstract ListProperty<String> getPackages();

  @Input
  public abstract ListProperty<String> getModIds();

  @TaskAction
  public void verify() {
    List<String> bundled;
    try (InputStream jar = Files.newInputStream(getJar().get().getAsFile().toPath())) {
      bundled = BundledMods.find(jar, getPackages().get(), getModIds().get());
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + getJar().get(), e);
    }
    if (!bundled.isEmpty()) {
      throw new GradleException(
          "Code of a mod that must not be nested is bundled into the mod jar:\n"
              + String.join("\n", bundled));
    }
  }
}
