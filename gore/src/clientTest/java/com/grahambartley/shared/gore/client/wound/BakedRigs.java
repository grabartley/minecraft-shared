package com.grahambartley.shared.gore.client.wound;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

final class BakedRigs {

  static final Path ENTITY_GEO =
      Path.of("src/client/resources/assets/grahambartley_gore/geo/entity");
  static final Path RIG_BODIES =
      Path.of("src/client/resources/assets/grahambartley_gore/grahambartley_gore/rig_body");
  static final List<String> MAIMABLE = List.of("player_wide", "player_slim");

  private BakedRigs() {}

  static BakedGeoModel load(final String rig) throws IOException {
    final Model model =
        KeyFramesAdapter.GEO_GSON.fromJson(
            Files.readString(ENTITY_GEO.resolve(rig + ".geo.json")), Model.class);
    return BakedModelFactory.getForNamespace("grahambartley_gore")
        .constructGeoModel(GeometryTree.fromModel(model));
  }

  static RigBody body(final String rig) throws IOException {
    return RigBody.CODEC
        .parse(
            JsonOps.INSTANCE,
            JsonParser.parseString(Files.readString(RIG_BODIES.resolve(rig + ".json"))))
        .getOrThrow();
  }

  static GeoBone bone(final BakedGeoModel model, final String name) {
    return model.getBone(name).orElseThrow(() -> new AssertionError("no bone " + name));
  }

  static List<Vector3f> corners(final GeoCube cube) {
    final List<Vector3f> points = new ArrayList<>();
    for (final GeoQuad quad : cube.quads()) {
      if (quad == null) {
        continue;
      }
      for (final GeoVertex vertex : quad.vertices()) {
        if (points.stream().noneMatch(point -> point.distance(vertex.position()) < 1.0e-5F)) {
          points.add(new Vector3f(vertex.position()));
        }
      }
    }
    return points;
  }
}
