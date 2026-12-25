package com.grahambartley.shared.gore.client.option;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions;
import com.grahambartley.shared.gore.migration.Adoptions.LegacyClientLevel;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public final class GoreLevelStore {

  static final String FILE = "client.json";
  static final String GORE = "gore";

  private static volatile GoreLevel level = GoreLevel.FULL;
  private static volatile Path file;

  private GoreLevelStore() {}

  public static void load(final Path config) {
    file = file(config);
    level = load(config, Adoptions.legacyClientLevels());
  }

  public static GoreLevel level() {
    return level;
  }

  public static void set(final GoreLevel next) {
    final GoreLevel before = level;
    level = next;
    if (file != null) {
      write(file, next);
    }
    if (before != next) {
      GoreClientEvents.LEVEL_CHANGED.invoker().changed(before, next);
    }
  }

  static Path file(final Path config) {
    return config.resolve(Gore.MOD_ID).resolve(FILE);
  }

  static GoreLevel load(final Path config, final List<LegacyClientLevel> legacy) {
    final Path file = file(config);
    if (Files.exists(file)) {
      return GoreSettingsStore.json(file)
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
              ? GoreSettingsStore.json(file).flatMap(json -> level(json, old.key()))
              : Optional.empty();
      if (level.isPresent()) {
        return level.get();
      }
    }
    return GoreLevel.FULL;
  }

  static void write(final Path file, final GoreLevel level) {
    final JsonObject root = new JsonObject();
    root.addProperty(GORE, level.id());
    GoreSettingsStore.write(file, root);
  }

  private static Optional<GoreLevel> level(final JsonElement json, final String key) {
    return json.isJsonObject()
            && json.getAsJsonObject().get(key) instanceof JsonPrimitive value
            && value.isString()
        ? GoreLevel.byId(value.getAsString())
        : Optional.empty();
  }
}
