package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

public record SharedVersions(
    String minecraft,
    String yarnMappings,
    String loader,
    String fabricApi,
    String geckolib,
    String checkstyle,
    String junit,
    String mockito,
    String jacoco,
    String googleJavaFormat,
    String library) {

  static final String RESOURCE = "versions.properties";

  public static SharedVersions load() {
    try (InputStream stream = SharedVersions.class.getResourceAsStream(RESOURCE)) {
      if (stream == null) {
        throw new IllegalStateException(RESOURCE + " is missing from the plugin jar");
      }
      Properties properties = new Properties();
      properties.load(stream);
      return from(properties);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + RESOURCE, e);
    }
  }

  static SharedVersions from(Properties properties) {
    return new SharedVersions(
        read(properties, "minecraft"),
        read(properties, "yarnMappings"),
        read(properties, "loader"),
        read(properties, "fabricApi"),
        read(properties, "geckolib"),
        read(properties, "checkstyle"),
        read(properties, "junit"),
        read(properties, "mockito"),
        read(properties, "jacoco"),
        read(properties, "googleJavaFormat"),
        read(properties, "library"));
  }

  private static String read(Properties properties, String key) {
    String value = properties.getProperty(key, "").strip();
    if (value.isEmpty() || value.contains("${")) {
      throw new IllegalStateException(RESOURCE + " has no version for " + key);
    }
    return value;
  }
}
