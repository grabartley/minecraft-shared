package com.grahambartley.shared.gore.client.option;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions.LegacyClientLevel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public final class GoreOptionsFile {

  static final String FILE = "client.json";
  static final String GORE = "gore";

  private GoreOptionsFile() {}

  public static Path file(final Path config) {
    return config.resolve(Gore.MOD_ID).resolve(FILE);
  }

  public static GoreLevel load(final Path config, final List<LegacyClientLevel> legacy) {
    final Path file = file(config);
    if (Files.exists(file)) {
      return json(file)
          .flatMap(json -> level(json, GORE))
          .orElseGet(
              () -> {
                Gore.LOGGER.error("Kept {} as it is and drew gore at the default level", file);
                return GoreLevel.FULL;
              });
    }
    final GoreLevel adopted = adopt(config, legacy);
    write(file, adopted);
    return adopted;
  }

  static GoreLevel adopt(final Path config, final List<LegacyClientLevel> legacy) {
    for (final LegacyClientLevel old : legacy) {
      final Path file = config.resolve(old.file());
      final Optional<GoreLevel> level =
          Files.exists(file)
              ? json(file).flatMap(json -> level(json, old.key()))
              : Optional.empty();
      if (level.isPresent()) {
        return level.get();
      }
    }
    return GoreLevel.FULL;
  }

  public static void write(final Path file, final GoreLevel level) {
    final JsonObject root = new JsonObject();
    root.addProperty(GORE, level.id());
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(
          file,
          new GsonBuilder().setPrettyPrinting().create().toJson(root),
          StandardCharsets.UTF_8);
    } catch (IOException error) {
      Gore.LOGGER.error("Could not write {}: {}", file, error.getMessage());
    }
  }

  private static Optional<GoreLevel> level(final JsonElement json, final String key) {
    return json.isJsonObject()
            && json.getAsJsonObject().get(key) instanceof JsonPrimitive value
            && value.isString()
        ? GoreLevel.byId(value.getAsString())
        : Optional.empty();
  }

  private static Optional<JsonElement> json(final Path file) {
    try {
      return Optional.of(JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)));
    } catch (IOException | RuntimeException error) {
      Gore.LOGGER.error("Kept {} as it is and could not read it: {}", file, error.getMessage());
      return Optional.empty();
    }
  }
}
