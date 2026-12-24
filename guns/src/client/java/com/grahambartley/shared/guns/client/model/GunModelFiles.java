package com.grahambartley.shared.guns.client.model;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.Guns;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceFinder;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

record GunModelFiles(Map<Identifier, GunModel> guns, Map<Identifier, GunModModel> mods) {

  static final String GUNS = "gun_models";
  static final String MODS = "gun_mod_models";

  private static final Logger LOGGER = LoggerFactory.getLogger(Guns.MOD_ID);

  GunModelFiles {
    guns = Map.copyOf(guns);
    mods = Map.copyOf(mods);
  }

  static GunModelFiles load(final ResourceManager manager) {
    return new GunModelFiles(
        read(manager, GUNS, GunModel.CODEC, LOGGER::error),
        read(manager, MODS, GunModModel.CODEC, LOGGER::error));
  }

  static <T> Map<Identifier, T> read(
      final ResourceManager manager,
      final String directory,
      final Codec<T> codec,
      final Consumer<String> problems) {
    final ResourceFinder finder = ResourceFinder.json(directory);
    final Map<Identifier, T> read = new HashMap<>();
    for (final Map.Entry<Identifier, Resource> file : finder.findResources(manager).entrySet()) {
      final Identifier id = finder.toResourceId(file.getKey());
      try (Reader reader = file.getValue().getReader()) {
        codec
            .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
            .resultOrPartial(error -> problems.accept(skipped(directory, id, error)))
            .ifPresent(value -> read.put(id, value));
      } catch (IOException | RuntimeException error) {
        problems.accept(skipped(directory, id, error.getMessage()));
      }
    }
    return read;
  }

  private static String skipped(final String directory, final Identifier id, final String error) {
    return "Skipped " + directory + " file " + id + ": " + error;
  }

  List<Identifier> parts() {
    return Stream.concat(
            guns.values().stream().flatMap(GunModel::models),
            mods.values().stream().flatMap(GunModModel::models))
        .distinct()
        .toList();
  }

  List<Identifier> textures() {
    return mods.values().stream()
        .flatMap(mod -> mod.textures().values().stream())
        .distinct()
        .toList();
  }
}
