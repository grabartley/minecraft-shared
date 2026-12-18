package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "It only checks its inputs and writes no output")
public abstract class VerifyRemappedNames extends DefaultTask {

  @InputFile
  @PathSensitive(PathSensitivity.NONE)
  public abstract RegularFileProperty getJar();

  @TaskAction
  public void verify() {
    List<String> found;
    try (InputStream jar = Files.newInputStream(getJar().get().getAsFile().toPath())) {
      found = UnmappedNames.find(jar);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + getJar().get(), e);
    }
    if (!found.isEmpty()) {
      throw new GradleException(UnmappedNames.message(found));
    }
  }
}
