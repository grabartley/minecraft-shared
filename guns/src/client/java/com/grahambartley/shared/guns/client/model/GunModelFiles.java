package com.grahambartley.shared.guns.client.model;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.data.DataFiles;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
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
    return load(manager, LOGGER::error);
  }

  static GunModelFiles load(final ResourceManager manager, final Consumer<String> problems) {
    return new GunModelFiles(
        read(manager, GUNS, GunModel.CODEC, problems),
        read(manager, MODS, GunModModel.CODEC, problems));
  }

  private static <T> Map<Identifier, T> read(
      final ResourceManager manager,
      final String directory,
      final Codec<T> codec,
      final Consumer<String> problems) {
    final DataFiles files = new DataFiles(directory + " file", problems);
    return files.decoded(files.json(manager, directory), codec);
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
