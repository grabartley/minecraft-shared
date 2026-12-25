package com.grahambartley.shared.gore.client.option;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreConfig;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions;
import com.grahambartley.shared.gore.migration.Adoptions.LegacyClientLevel;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;

public final class GoreLevelStore {

  public static final String GORE = "gore";

  private static volatile GoreLevel level = GoreLevel.FULL;

  private GoreLevelStore() {}

  public static void load(final Path config) {
    adopt(config, Adoptions.legacyClientLevels());
    level = ClientSettings.value(GoreConfig.LEVEL);
  }

  public static GoreLevel level() {
    return level;
  }

  public static Optional<Text> set(final GoreLevel next) {
    return ClientSettings.set(GoreConfig.LEVEL, next);
  }

  public static void changed(final GoreLevel next) {
    final GoreLevel before = level;
    level = next;
    if (before != next) {
      GoreClientEvents.LEVEL_CHANGED.invoker().changed(before, next);
    }
  }

  static void adopt(final Path config, final List<LegacyClientLevel> legacy) {
    final Path file = config.resolve(GoreConfig.SPEC.clientFile());
    if (Files.exists(file)) {
      return;
    }
    legacy.stream()
        .flatMap(old -> level(config, old).stream())
        .findFirst()
        .ifPresent(
            adopted -> {
              final JsonObject root = new JsonObject();
              root.addProperty(GORE, adopted.id());
              GoreSettingsStore.write(file, root);
            });
  }

  private static Optional<GoreLevel> level(final Path config, final LegacyClientLevel old) {
    final Path file = config.resolve(old.file());
    return Files.exists(file)
        ? GoreSettingsStore.json(file).flatMap(json -> level(json, old.key()))
        : Optional.empty();
  }

  private static Optional<GoreLevel> level(final JsonElement json, final String key) {
    return json.isJsonObject()
            && json.getAsJsonObject().get(key) instanceof JsonPrimitive value
            && value.isString()
        ? GoreLevel.byId(value.getAsString())
        : Optional.empty();
  }
}
