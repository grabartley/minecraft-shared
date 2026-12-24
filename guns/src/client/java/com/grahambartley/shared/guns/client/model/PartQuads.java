package com.grahambartley.shared.guns.client.model;

import java.util.Map;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

final class PartQuads {

  static final int CORNERS = 4;
  static final int U = 4;
  static final int V = 5;
  static final float PIXELS = 16.0F;

  private PartQuads() {}

  static BakedQuad moved(final BakedQuad quad, final Vec3d pixels) {
    final int[] vertices = quad.getVertexData().clone();
    final int stride = vertices.length / CORNERS;
    for (int corner = 0; corner < vertices.length; corner += stride) {
      add(vertices, corner, pixels.x);
      add(vertices, corner + 1, pixels.y);
      add(vertices, corner + 2, pixels.z);
    }
    return copy(quad, vertices, quad.getSprite());
  }

  static BakedQuad retextured(final BakedQuad quad, final Map<Identifier, Sprite> swaps) {
    final Sprite old = quad.getSprite();
    final Sprite next = swaps.get(old.getContents().getId());
    if (next == null) {
      return quad;
    }
    final int[] vertices = quad.getVertexData().clone();
    final int stride = vertices.length / CORNERS;
    for (int corner = 0; corner < vertices.length; corner += stride) {
      final float u = Float.intBitsToFloat(vertices[corner + U]);
      final float v = Float.intBitsToFloat(vertices[corner + V]);
      vertices[corner + U] =
          Float.floatToRawIntBits(
              across(u, old.getMinU(), old.getMaxU(), next.getMinU(), next.getMaxU()));
      vertices[corner + V] =
          Float.floatToRawIntBits(
              across(v, old.getMinV(), old.getMaxV(), next.getMinV(), next.getMaxV()));
    }
    return copy(quad, vertices, next);
  }

  static float across(
      final float at, final float from, final float to, final float nextFrom, final float nextTo) {
    return nextFrom + (at - from) / (to - from) * (nextTo - nextFrom);
  }

  private static void add(final int[] vertices, final int index, final double pixels) {
    vertices[index] =
        Float.floatToRawIntBits(Float.intBitsToFloat(vertices[index]) + (float) pixels / PIXELS);
  }

  private static BakedQuad copy(final BakedQuad quad, final int[] vertices, final Sprite sprite) {
    return new BakedQuad(vertices, quad.getColorIndex(), quad.getFace(), sprite, quad.hasShade());
  }
}
