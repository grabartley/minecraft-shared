package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SharedVersionsTest {

  private static final Path BUILD_VERSIONS = Path.of("..", "gradle.properties");
  private static final String LIBRARY_VERSION_PROPERTY = "sharedLibraryVersion";

  @Test
  void theBundledVersionsAreTheOnesThisRepoBuildsWith() throws IOException {
    String library = System.getProperty(LIBRARY_VERSION_PROPERTY);
    assertNotNull(library, LIBRARY_VERSION_PROPERTY + " is set only by the Gradle test task");
    Properties build = new Properties();
    try (Reader reader = Files.newBufferedReader(BUILD_VERSIONS)) {
      build.load(reader);
    }

    assertEquals(
        new SharedVersions(
            build.getProperty("minecraft_version"),
            build.getProperty("yarn_mappings"),
            build.getProperty("loader_version"),
            build.getProperty("fabric_version"),
            build.getProperty("geckolib_version"),
            build.getProperty("checkstyle_version"),
            build.getProperty("junit_version"),
            build.getProperty("mockito_version"),
            build.getProperty("jacoco_version"),
            build.getProperty("google_java_format_version"),
            library),
        SharedVersions.load());
  }

  @Test
  void everyVersionIsReadFromItsOwnKey() {
    assertEquals(
        new SharedVersions("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"),
        SharedVersions.from(complete()));
  }

  @Test
  void surroundingSpaceIsIgnored() {
    Properties properties = complete();
    properties.setProperty("loader", "  0.20.1 ");

    assertEquals("0.20.1", SharedVersions.from(properties).loader());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "${loaderVersion}"})
  void aBlankOrUnexpandedVersionIsRefused(String value) {
    Properties properties = complete();
    properties.setProperty("loader", value);

    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> SharedVersions.from(properties));
    assertTrue(error.getMessage().contains("loader"), error.getMessage());
  }

  @Test
  void aMissingVersionIsRefused() {
    Properties properties = complete();
    properties.remove("googleJavaFormat");

    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> SharedVersions.from(properties));
    assertTrue(error.getMessage().contains("googleJavaFormat"), error.getMessage());
  }

  private static Properties complete() {
    Properties properties = new Properties();
    String[] keys = {
      "minecraft",
      "yarnMappings",
      "loader",
      "fabricApi",
      "geckolib",
      "checkstyle",
      "junit",
      "mockito",
      "jacoco",
      "googleJavaFormat",
      "library"
    };
    for (int at = 0; at < keys.length; at++) {
      properties.setProperty(keys[at], String.valueOf(at + 1));
    }
    return properties;
  }
}
