package com.grahambartley.shared.menus.client.recipe;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.menus.MenusModule;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.util.Identifier;

final class PanelMemory {

  private static final String FILE = "recipe_panels.json";

  private final Path file;
  private final JsonObject open;

  PanelMemory(final Path config) {
    this.file = config.resolve(MenusModule.MOD_ID).resolve(FILE);
    this.open = read(file);
  }

  boolean isOpen(final Identifier station) {
    return !(open.get(station.toString()) instanceof JsonPrimitive value && value.isBoolean())
        || open.get(station.toString()).getAsBoolean();
  }

  void remember(final Identifier station, final boolean isOpen) {
    open.addProperty(station.toString(), isOpen);
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(
          file,
          new GsonBuilder().setPrettyPrinting().create().toJson(open),
          StandardCharsets.UTF_8);
    } catch (IOException error) {
      MenusModule.LOGGER.error("Could not write {}: {}", file, error.getMessage());
    }
  }

  private static JsonObject read(final Path file) {
    if (!Files.exists(file)) {
      return new JsonObject();
    }
    try {
      return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException | RuntimeException error) {
      MenusModule.LOGGER.error(
          "Could not read {}, so every recipe panel starts open: {}", file, error.getMessage());
      return new JsonObject();
    }
  }
}
