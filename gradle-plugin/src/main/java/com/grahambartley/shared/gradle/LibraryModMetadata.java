package com.grahambartley.shared.gradle;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class LibraryModMetadata {

  static final String NAME_PREFIX = "GB ";
  static final String LIBRARY_BADGE = "library";
  static final String PARENT_ID = "grahambartley_shared";
  static final String PARENT_NAME = "GB Library";
  static final String PARENT_DESCRIPTION = "Shared code used by Graham Bartley's mods.";
  private static final String FABRIC_MOD_JSON = "fabric.mod.json";
  private static final String NAME = "name";
  private static final String CUSTOM = "custom";
  private static final String MOD_MENU = "modmenu";
  private static final String BADGES = "badges";
  private static final String PARENT = "parent";

  private LibraryModMetadata() {}

  public static String nameOf(String module) {
    return NAME_PREFIX
        + Arrays.stream(module.split("-"))
            .filter(word -> !word.isEmpty())
            .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
            .collect(Collectors.joining(" "));
  }

  public static JsonObject parent() {
    JsonObject parent = new JsonObject();
    parent.addProperty("id", PARENT_ID);
    parent.addProperty(NAME, PARENT_NAME);
    parent.addProperty("description", PARENT_DESCRIPTION);
    parent.add(BADGES, libraryBadges());
    return parent;
  }

  public static List<String> sourceProblems(String module, JsonObject source) {
    List<String> problems = new ArrayList<>();
    for (String key : List.of(NAME, CUSTOM)) {
      if (source.has(key)) {
        problems.add(
            module
                + ": fabric.mod.json sets \""
                + key
                + "\". The build sets it for every module, so remove it.");
      }
    }
    return problems;
  }

  public static JsonObject withLibraryMetadata(String module, JsonObject source) {
    List<String> problems = sourceProblems(module, source);
    if (!problems.isEmpty()) {
      throw new IllegalStateException(String.join("\n", problems));
    }
    JsonObject built = source.deepCopy();
    built.addProperty(NAME, nameOf(module));
    JsonObject modMenu = new JsonObject();
    modMenu.add(BADGES, libraryBadges());
    modMenu.add(PARENT, parent());
    JsonObject custom = new JsonObject();
    custom.add(MOD_MENU, modMenu);
    built.add(CUSTOM, custom);
    return built;
  }

  public static List<String> builtProblems(String module, JsonObject built) {
    List<String> problems = new ArrayList<>();
    String expectedName = nameOf(module);
    JsonElement name = built.get(NAME);
    if (name == null || !name.isJsonPrimitive() || !expectedName.equals(name.getAsString())) {
      problems.add(module + ": the built fabric.mod.json is not named \"" + expectedName + "\"");
    }
    JsonObject modMenu = modMenu(built);
    if (modMenu == null || !libraryBadges().equals(modMenu.get(BADGES))) {
      problems.add(
          module
              + ": the built fabric.mod.json lacks the Mod Menu \""
              + LIBRARY_BADGE
              + "\" badge");
    }
    if (modMenu == null || !parent().equals(modMenu.get(PARENT))) {
      problems.add(
          module + ": the built fabric.mod.json lacks the Mod Menu \"" + PARENT_NAME + "\" parent");
    }
    return problems;
  }

  public static JsonObject readFromJar(InputStream jar) throws IOException {
    ZipInputStream zip = new ZipInputStream(jar);
    ZipEntry entry;
    while ((entry = zip.getNextEntry()) != null) {
      if (entry.getName().equals(FABRIC_MOD_JSON)) {
        return JsonParser.parseReader(new InputStreamReader(zip, StandardCharsets.UTF_8))
            .getAsJsonObject();
      }
    }
    throw new IllegalStateException("The jar has no " + FABRIC_MOD_JSON);
  }

  public static void main(String[] args) throws IOException {
    String module = args[1];
    switch (args[0]) {
      case "write" -> write(module, Path.of(args[2]), Path.of(args[3]));
      case "verify" -> verify(module, Path.of(args[2]));
      default -> throw new IllegalArgumentException("Unknown action " + args[0]);
    }
  }

  private static void write(String module, Path source, Path target) throws IOException {
    JsonObject built;
    try (Reader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
      built = withLibraryMetadata(module, JsonParser.parseReader(reader).getAsJsonObject());
    }
    Files.createDirectories(target.getParent());
    Files.writeString(
        target,
        new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(built) + "\n",
        StandardCharsets.UTF_8);
  }

  private static void verify(String module, Path jar) throws IOException {
    List<String> problems;
    try (InputStream in = Files.newInputStream(jar)) {
      problems = builtProblems(module, readFromJar(in));
    }
    if (!problems.isEmpty()) {
      throw new IllegalStateException(jar + "\n" + String.join("\n", problems));
    }
  }

  private static JsonObject modMenu(JsonObject built) {
    JsonElement custom = built.get(CUSTOM);
    if (custom == null || !custom.isJsonObject()) {
      return null;
    }
    JsonElement modMenu = custom.getAsJsonObject().get(MOD_MENU);
    return modMenu != null && modMenu.isJsonObject() ? modMenu.getAsJsonObject() : null;
  }

  private static JsonArray libraryBadges() {
    JsonArray badges = new JsonArray();
    badges.add(LIBRARY_BADGE);
    return badges;
  }
}
