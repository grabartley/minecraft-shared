package com.grahambartley.shared.guns.client.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

public final class AssembledGunModel implements BakedModel {

  private static final long SEED = 42L;

  private final BakedModel gun;
  private final ModelOverrideList overrides;
  private final Vec3d muzzleMove;
  private final ModelTransformation views;
  private final Map<Direction, List<BakedQuad>> quads = new HashMap<>();

  AssembledGunModel(
      final BakedModel gun,
      final GunAssembly assembly,
      final Function<Identifier, BakedModel> parts,
      final Map<Identifier, Sprite> sprites,
      final ModelOverrideList overrides,
      @Nullable final AssembledGunModel standard) {
    this.gun = gun;
    this.overrides = overrides;
    this.muzzleMove = assembly.muzzleMove();
    final Map<Identifier, Sprite> swaps = new HashMap<>();
    assembly.textures().forEach((from, to) -> swaps.put(from, sprites.get(to)));
    quads.put(null, side(null, assembly, parts, swaps));
    for (final Direction side : Direction.values()) {
      quads.put(side, side(side, assembly, parts, swaps));
    }
    this.views =
        standard == null || gun.isBuiltin()
            ? gun.getTransformation()
            : ViewFit.fitted(gun.getTransformation(), standard.every(), every());
  }

  private List<BakedQuad> every() {
    return quads.values().stream().flatMap(List::stream).toList();
  }

  public static Vec3d muzzleMove(final BakedModel model) {
    return model instanceof AssembledGunModel assembled ? assembled.muzzleMove : Vec3d.ZERO;
  }

  private List<BakedQuad> side(
      @Nullable final Direction side,
      final GunAssembly assembly,
      final Function<Identifier, BakedModel> parts,
      final Map<Identifier, Sprite> swaps) {
    final List<BakedQuad> drawn = new ArrayList<>();
    for (final BakedQuad quad : gun.getQuads(null, side, Random.create(SEED))) {
      drawn.add(PartQuads.retextured(quad, swaps));
    }
    for (final GunAssembly.Part part : assembly.parts()) {
      for (final BakedQuad quad :
          parts.apply(part.model()).getQuads(null, side, Random.create(SEED))) {
        final BakedQuad moved = PartQuads.moved(quad, part.move());
        drawn.add(part.standard() ? PartQuads.retextured(moved, swaps) : moved);
      }
    }
    return List.copyOf(drawn);
  }

  @Override
  public List<BakedQuad> getQuads(
      @Nullable final BlockState state, @Nullable final Direction side, final Random random) {
    return quads.get(side);
  }

  @Override
  public boolean useAmbientOcclusion() {
    return gun.useAmbientOcclusion();
  }

  @Override
  public boolean hasDepth() {
    return gun.hasDepth();
  }

  @Override
  public boolean isSideLit() {
    return gun.isSideLit();
  }

  @Override
  public boolean isBuiltin() {
    return gun.isBuiltin();
  }

  @Override
  public Sprite getParticleSprite() {
    return gun.getParticleSprite();
  }

  @Override
  public ModelTransformation getTransformation() {
    return views;
  }

  @Override
  public ModelOverrideList getOverrides() {
    return overrides;
  }
}
