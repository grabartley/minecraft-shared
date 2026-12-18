package com.grahambartley.shared.gore.client.wound;

import java.util.function.Predicate;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public record PieceShape(Vector3f centre, float halfDepth) {

  public static PieceShape of(final GeoBone root, final Predicate<GeoBone> skip) {
    final Vector3f min = new Vector3f(Float.MAX_VALUE);
    final Vector3f max = new Vector3f(-Float.MAX_VALUE);
    grow(root, skip, min, max);
    if (min.x > max.x) {
      return new PieceShape(new Vector3f(), 0.0F);
    }
    return new PieceShape(new Vector3f(min).add(max).mul(0.5F), (max.z - min.z) / 2.0F);
  }

  private static void grow(
      final GeoBone bone, final Predicate<GeoBone> skip, final Vector3f min, final Vector3f max) {
    if (skip.test(bone)) {
      return;
    }
    for (final GeoCube cube : bone.getCubes()) {
      for (final GeoQuad quad : cube.quads()) {
        if (quad == null) {
          continue;
        }
        for (final GeoVertex vertex : quad.vertices()) {
          min.min(vertex.position());
          max.max(vertex.position());
        }
      }
    }
    for (final GeoBone child : bone.getChildBones()) {
      grow(child, skip, min, max);
    }
  }
}
