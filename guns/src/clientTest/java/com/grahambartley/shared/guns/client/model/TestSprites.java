package com.grahambartley.shared.guns.client.model;

import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.client.texture.SpriteDimensions;
import net.minecraft.resource.metadata.ResourceMetadata;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

final class TestSprites {

  static final int SIZE = 16;
  private static final int ATLAS = 64;
  private static final int STRIDE = 8;

  private TestSprites() {}

  private static final class Placed extends Sprite {

    private Placed(final SpriteContents contents, final int x, final int y) {
      super(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, contents, ATLAS, ATLAS, x, y);
    }
  }

  static Sprite sprite(final Identifier id, final int x, final int y) {
    return new Placed(
        new SpriteContents(
            id,
            new SpriteDimensions(SIZE, SIZE),
            new NativeImage(SIZE, SIZE, false),
            ResourceMetadata.NONE),
        x,
        y);
  }

  static BakedQuad quad(final Sprite sprite, final float at) {
    return quad(sprite, at, at, at);
  }

  static BakedQuad quad(final Sprite sprite, final float... at) {
    final int[] vertices = new int[PartQuads.CORNERS * STRIDE];
    for (int corner = 0; corner < PartQuads.CORNERS; corner++) {
      final int start = corner * STRIDE;
      for (int axis = 0; axis < 3; axis++) {
        vertices[start + axis] = Float.floatToRawIntBits(at[axis]);
      }
      vertices[start + PartQuads.U] =
          Float.floatToRawIntBits(corner < 2 ? sprite.getMinU() : sprite.getMaxU());
      vertices[start + PartQuads.V] =
          Float.floatToRawIntBits(corner % 2 == 0 ? sprite.getMinV() : sprite.getMaxV());
    }
    return new BakedQuad(vertices, 0, Direction.UP, sprite, true);
  }

  static float at(final BakedQuad quad, final int corner, final int field) {
    return Float.intBitsToFloat(quad.getVertexData()[corner * STRIDE + field]);
  }
}
