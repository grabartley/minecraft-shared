package com.grahambartley.shared.gore.settings;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.migration.GoreMigration;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

public final class GoreSettingsStore {

  public static final String FILE = "gore-settings.json";

  private static volatile GoreSettings current = GoreSettings.DEFAULT;

  private GoreSettingsStore() {}

  public static GoreSettings current() {
    return current;
  }

  public static void open(final Path world) {
    current = resolve(world, GoreMigration.legacySettings());
  }

  public static void load(final MinecraftServer server) {
    final Path world = server.getSavePath(WorldSavePath.ROOT);
    current = load(world, GoreMigration.legacySettings());
  }

  public static void save(final MinecraftServer server, final GoreSettings next) {
    write(file(server.getSavePath(WorldSavePath.ROOT)), next);
    current = next;
  }

  public static void reset() {
    current = GoreSettings.DEFAULT;
  }

  public static Path file(final Path world) {
    return world.resolve(Gore.MOD_ID).resolve(FILE);
  }

  public static GoreSettings load(final Path world, final List<LegacySettings> legacy) {
    final GoreSettings settings = resolve(world, legacy);
    if (!Files.exists(file(world))) {
      write(file(world), settings);
    }
    return settings;
  }

  static GoreSettings resolve(final Path world, final List<LegacySettings> legacy) {
    final Path file = file(world);
    if (Files.exists(file)) {
      return read(file).orElse(GoreSettings.DEFAULT);
    }
    GoreSettings moved = GoreSettings.DEFAULT;
    for (final LegacySettings settings : legacy) {
      final Path old = world.resolve(settings.file());
      final Optional<JsonElement> json = Files.exists(old) ? json(old) : Optional.empty();
      if (json.isPresent() && json.get().isJsonObject()) {
        moved = settings.read(json.get().getAsJsonObject(), moved);
      }
    }
    return moved;
  }

  public static void write(final Path file, final GoreSettings settings) {
    final DataResult<JsonElement> encoded =
        GoreSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings);
    encoded
        .result()
        .ifPresent(
            json -> {
              try {
                Files.createDirectories(file.getParent());
                Files.writeString(
                    file,
                    new GsonBuilder().setPrettyPrinting().create().toJson(json),
                    StandardCharsets.UTF_8);
              } catch (IOException error) {
                Gore.LOGGER.error("Could not write {}: {}", file, error.getMessage());
              }
            });
  }

  static Optional<GoreSettings> read(final Path file) {
    return json(file)
        .flatMap(
            json -> {
              final DataResult<GoreSettings> parsed =
                  GoreSettings.CODEC.parse(JsonOps.INSTANCE, json);
              parsed
                  .error()
                  .ifPresent(
                      error ->
                          Gore.LOGGER.error(
                              "Kept {} as it is and used the default gore settings: {}",
                              file,
                              error.message()));
              return parsed.result();
            });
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
