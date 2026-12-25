package com.grahambartley.shared.gradle;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "It only checks its inputs and writes no output")
public abstract class VerifySideSafety extends DefaultTask {

  @InputFiles
  @PathSensitive(PathSensitivity.RELATIVE)
  public abstract ConfigurableFileCollection getSources();

  @Input
  public abstract ListProperty<String> getClientOnlyReferences();

  @TaskAction
  public void verify() {
    Map<String, String> sources = new HashMap<>();
    for (File file : getSources().getFiles()) {
      try {
        sources.put(file.getPath(), Files.readString(file.toPath(), StandardCharsets.UTF_8));
      } catch (IOException e) {
        throw new UncheckedIOException("Could not read " + file, e);
      }
    }
    List<String> violations = violations(sources, getClientOnlyReferences().get());
    if (!violations.isEmpty()) {
      throw new GradleException(
          "Main source set side-safety violations found:\n" + String.join("\n", violations));
    }
  }

  static List<String> violations(
      Map<String, String> sourcesByPath, List<String> clientOnlyReferences) {
    SortedMap<String, String> sorted = new TreeMap<>(sourcesByPath);
    List<String> violations = new ArrayList<>();
    sorted.forEach(
        (path, source) -> {
          for (String reference : clientOnlyReferences) {
            if (source.contains(reference)) {
              violations.add(path + ": contains '" + reference + "'");
            }
          }
        });
    return violations;
  }
}
