package com.grahambartley.shared.gore.client.wound;

import com.google.gson.JsonParser;
import com.grahambartley.shared.gore.Gore;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

public final class RigBodies implements SimpleSynchronousResourceReloadListener {

  static final String FOLDER = Gore.MOD_ID + "/rig_body";
  static final String GEO_FOLDER = "geo/entity/";
  static final String GEO_SUFFIX = ".geo.json";

  private static volatile Map<Identifier, RigBody> bodies = Map.of();

  public static void register() {
    ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
        .registerReloadListener(new RigBodies());
  }

  public static RigBody of(final Identifier geo) {
    return bodies.getOrDefault(geo, RigBody.NONE);
  }

  static Identifier geoFor(final Identifier file) {
    final String path = file.getPath();
    final String name = path.substring(FOLDER.length() + 1, path.length() - ".json".length());
    return Identifier.of(file.getNamespace(), GEO_FOLDER + name + GEO_SUFFIX);
  }

  @Override
  public Identifier getFabricId() {
    return Gore.id("rig_body");
  }

  @Override
  public void reload(final ResourceManager manager) {
    final Map<Identifier, RigBody> loaded = new HashMap<>();
    manager
        .findResources(FOLDER, file -> file.getPath().endsWith(".json"))
        .forEach(
            (file, resource) -> {
              try (Reader reader = resource.getReader()) {
                RigBody.CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .resultOrPartial(error -> Gore.LOGGER.error("Bad rig body {}: {}", file, error))
                    .ifPresent(body -> loaded.put(geoFor(file), body));
              } catch (final IOException | RuntimeException e) {
                Gore.LOGGER.error("Could not read rig body {}", file, e);
              }
            });
    bodies = Map.copyOf(loaded);
  }
}
