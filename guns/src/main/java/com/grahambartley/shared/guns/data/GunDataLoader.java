package com.grahambartley.shared.guns.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunStat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceFinder;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GunDataLoader implements SimpleSynchronousResourceReloadListener {

  public static final String GUNS = "guns";
  public static final String AMMO = "gun_ammo";
  public static final String MODS = "gun_mods";

  private static final String OLD_MAGAZINES = "magazines";
  private static final List<String> STAT_FIELDS = List.of("stats", "crowded", "changes");
  private static final String INSTEAD =
      "Set capacity on the gun, and change capacity in the file of each magazine gun mod";

  private static final Logger LOGGER = LoggerFactory.getLogger(Guns.MOD_ID);

  @Override
  public Identifier getFabricId() {
    return Guns.id("gun_data");
  }

  @Override
  public void reload(final ResourceManager manager) {
    GunDefinitions.loaded(
        read(json(manager, GUNS), json(manager, AMMO), json(manager, MODS), LOGGER::error));
  }

  public static GunData read(
      final Map<Identifier, JsonElement> guns,
      final Map<Identifier, JsonElement> ammo,
      final Map<Identifier, JsonElement> mods,
      final Consumer<String> problems) {
    guns.forEach((id, json) -> outdated(id, json, problems));
    ammo.forEach((id, json) -> outdated(id, json, problems));
    mods.forEach((id, json) -> outdated(id, json, problems));
    return new GunData(
        decoded(guns, GunSpec.CODEC, problems),
        decoded(ammo, AmmoSpec.CODEC, problems),
        decoded(mods, ModSpec.CODEC, problems));
  }

  private static void outdated(
      final Identifier id, final JsonElement json, final Consumer<String> problems) {
    if (!(json instanceof JsonObject file)) {
      return;
    }
    if (file.has(OLD_MAGAZINES)) {
      problems.accept(
          "Gun data " + id + " sets " + OLD_MAGAZINES + ", which does nothing now. " + INSTEAD);
    }
    STAT_FIELDS.stream()
        .map(file::get)
        .filter(JsonObject.class::isInstance)
        .flatMap(stats -> ((JsonObject) stats).keySet().stream())
        .filter(GunStat::removed)
        .forEach(
            stat ->
                problems.accept(
                    "Gun data " + id + " sets " + stat + ", which does nothing now. " + INSTEAD));
  }

  static <T> Map<Identifier, T> decoded(
      final Map<Identifier, JsonElement> files,
      final Codec<T> codec,
      final Consumer<String> problems) {
    final Map<Identifier, T> decoded = new LinkedHashMap<>();
    files.forEach(
        (id, json) -> {
          final DataResult<T> result = codec.parse(JsonOps.INSTANCE, json);
          result
              .error()
              .ifPresent(
                  error -> problems.accept("Skipped gun data " + id + ": " + error.message()));
          result.result().ifPresent(value -> decoded.put(id, value));
        });
    return decoded;
  }

  private static Map<Identifier, JsonElement> json(
      final ResourceManager manager, final String directory) {
    final ResourceFinder finder = ResourceFinder.json(directory);
    final Map<Identifier, JsonElement> files = new LinkedHashMap<>();
    for (final Map.Entry<Identifier, Resource> file : finder.findResources(manager).entrySet()) {
      final Identifier id = finder.toResourceId(file.getKey());
      try (Reader reader = file.getValue().getReader()) {
        files.put(id, JsonParser.parseReader(reader));
      } catch (IOException | RuntimeException error) {
        LOGGER.error("Skipped gun data {}: {}", id, error.getMessage());
      }
    }
    return files;
  }
}
