package com.grahambartley.shared.gradle;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record FabricModJson(String id, String name, boolean generatesData, boolean listsGametests) {

  static final String DATAGEN_ENTRYPOINT = "fabric-datagen";
  static final String GAMETEST_ENTRYPOINT = "fabric-gametest";

  public static FabricModJson read(Path file) {
    if (!Files.isRegularFile(file)) {
      throw new IllegalStateException(
          file + " is missing. A mod built with this plugin declares its id there.");
    }
    try (Reader reader = Files.newBufferedReader(file)) {
      return parse(JsonParser.parseReader(reader), file);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + file, e);
    } catch (JsonParseException e) {
      throw new IllegalStateException(file + " is not valid JSON: " + e.getMessage(), e);
    }
  }

  private static FabricModJson parse(JsonElement root, Path file) {
    if (!root.isJsonObject()) {
      throw new IllegalStateException(file + " does not hold a JSON object");
    }
    JsonObject mod = root.getAsJsonObject();
    String id = text(mod, "id");
    if (id.isEmpty()) {
      throw new IllegalStateException(file + " has no id");
    }
    String name = text(mod, "name");
    return new FabricModJson(
        id,
        name.isEmpty() ? id : name,
        hasEntrypoint(mod, DATAGEN_ENTRYPOINT),
        hasEntrypoint(mod, GAMETEST_ENTRYPOINT));
  }

  private static boolean hasEntrypoint(JsonObject mod, String name) {
    JsonElement entrypoints = mod.get("entrypoints");
    return entrypoints != null
        && entrypoints.isJsonObject()
        && entrypoints.getAsJsonObject().has(name);
  }

  private static String text(JsonObject mod, String key) {
    JsonElement value = mod.get(key);
    return value != null && value.isJsonPrimitive() ? value.getAsString().strip() : "";
  }
}
