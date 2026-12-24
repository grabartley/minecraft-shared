package com.grahambartley.shared.guns.client.model;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

record FlatModel(Sprite sprite, float at, boolean isBuiltin, ModelOverrideList overrides)
    implements BakedModel {

  FlatModel(final Sprite sprite) {
    this(sprite, 0.5F);
  }

  FlatModel(final Sprite sprite, final float at) {
    this(sprite, at, false, ModelOverrideList.EMPTY);
  }

  @Override
  public List<BakedQuad> getQuads(
      final BlockState state, final Direction side, final Random random) {
    return side == null ? List.of(TestSprites.quad(sprite, at)) : List.of();
  }

  @Override
  public boolean useAmbientOcclusion() {
    return false;
  }

  @Override
  public boolean hasDepth() {
    return true;
  }

  @Override
  public boolean isSideLit() {
    return true;
  }

  @Override
  public Sprite getParticleSprite() {
    return sprite;
  }

  @Override
  public ModelTransformation getTransformation() {
    return ModelTransformation.NONE;
  }

  @Override
  public ModelOverrideList getOverrides() {
    return overrides;
  }
}
