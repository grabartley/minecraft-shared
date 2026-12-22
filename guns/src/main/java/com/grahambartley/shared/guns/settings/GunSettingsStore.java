package com.grahambartley.shared.guns.settings;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.LegacySettings;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.state.Adoptions;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GunSettingsStore {

  public static final String FILE = "gun-settings.json";

  private static final Logger LOGGER = LoggerFactory.getLogger(Guns.MOD_ID);

  private GunSettingsStore() {}

  public static void open(final Path world) {
    final Path file = file(world);
    GunDefinitions.overrides(
        Files.exists(file) ? read(file).orElse(GunOverrides.NONE) : GunOverrides.NONE);
  }

  public static void load(final MinecraftServer server) {
    final Path world = server.getSavePath(WorldSavePath.ROOT);
    if (!Files.exists(file(world))) {
      GunDefinitions.overrides(load(world, GunDefinitions.loaded(), Adoptions.settings()));
    }
  }

  public static void save(final MinecraftServer server, final GunOverrides next) {
    write(file(server.getSavePath(WorldSavePath.ROOT)), next);
    GunDefinitions.overrides(next);
    GunNetworking.syncAll(server);
  }

  public static Path file(final Path world) {
    return world.resolve(Guns.MOD_ID).resolve(FILE);
  }

  public static GunOverrides load(
      final Path world, final GunData data, final List<LegacySettings> legacy) {
    final Path file = file(world);
    if (Files.exists(file)) {
      return read(file).orElse(GunOverrides.NONE);
    }
    GunOverrides moved = GunOverrides.NONE;
    for (final LegacySettings settings : legacy) {
      final Path old = world.resolve(settings.file());
      final Optional<JsonElement> json = Files.exists(old) ? json(old) : Optional.empty();
      if (json.isPresent() && json.get().isJsonObject()) {
        moved = LegacyReading.read(settings, json.get().getAsJsonObject(), data, moved);
      }
    }
    write(file, moved);
    return moved;
  }

  public static void write(final Path file, final GunOverrides overrides) {
    final DataResult<JsonElement> encoded =
        GunOverrides.CODEC.encodeStart(JsonOps.INSTANCE, overrides);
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
                LOGGER.error("Could not write {}: {}", file, error.getMessage());
              }
            });
  }

  static Optional<GunOverrides> read(final Path file) {
    return json(file)
        .flatMap(
            json -> {
              final DataResult<GunOverrides> parsed =
                  GunOverrides.CODEC.parse(JsonOps.INSTANCE, json);
              parsed
                  .error()
                  .ifPresent(
                      error ->
                          LOGGER.error(
                              "Kept {} as it is and used no overrides: {}", file, error.message()));
              return parsed.result();
            });
  }

  private static Optional<JsonElement> json(final Path file) {
    try {
      return Optional.of(JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)));
    } catch (IOException | RuntimeException error) {
      LOGGER.error("Kept {} as it is and could not read it: {}", file, error.getMessage());
      return Optional.empty();
    }
  }
}
