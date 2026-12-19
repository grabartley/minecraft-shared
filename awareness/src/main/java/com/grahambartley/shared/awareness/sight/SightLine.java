package com.grahambartley.shared.awareness.sight;

import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

public final class SightLine {

  private SightLine() {}

  public static boolean clear(
      final BlockView world,
      final Vec3d from,
      final Vec3d to,
      final Optional<TagKey<Block>> seeThrough) {
    final Boolean blocked =
        BlockView.raycast(
            from,
            to,
            world,
            (view, pos) -> {
              final BlockState state = view.getBlockState(pos);
              if (seeThrough.isPresent() && state.isIn(seeThrough.get())) {
                return null;
              }
              return view.raycastBlock(
                          from,
                          to,
                          pos,
                          state.getCameraCollisionShape(view, pos, ShapeContext.absent()),
                          state)
                      != null
                  ? Boolean.TRUE
                  : null;
            },
            view -> Boolean.FALSE);
    return !blocked;
  }
}
