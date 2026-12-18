package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.api.Project;
import org.gradle.testfixtures.ProjectBuilder;

final class ModProjects {

  static final String MOD_JSON = "{\"id\": \"sample_mod\", \"name\": \"Sample Mod\"}";

  private ModProjects() {}

  static Project unapplied(Path folder, String gradleProperties) {
    return unapplied(folder, gradleProperties, MOD_JSON);
  }

  static Project unapplied(Path folder, String gradleProperties, String modJson) {
    try {
      Files.createDirectories(folder.resolve("src/main/resources"));
      Files.writeString(folder.resolve(ModPlugin.MOD_JSON), modJson);
      Files.writeString(folder.resolve("gradle.properties"), gradleProperties);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return ProjectBuilder.builder().withProjectDir(folder.toFile()).build();
  }

  static Project applied(Path folder, String gradleProperties) {
    Project project = unapplied(folder, gradleProperties);
    project.getPluginManager().apply(ModPlugin.class);
    return project;
  }

  static Project applied(Path folder) {
    return applied(folder, "");
  }

  static ModExtension mod(Project project) {
    return project.getExtensions().getByType(ModExtension.class);
  }
}
