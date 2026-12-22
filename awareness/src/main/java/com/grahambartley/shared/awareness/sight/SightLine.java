package com.grahambartley.shared.awareness.sight;

import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

public final class SightLine {

  private SightLine() {}

  public static boolean clear(
      final BlockView world,
      final Vec3d from,
      final Vec3d to,
      final Optional<TagKey<Block>> seeThrough) {
    return cast(world, from, to, seeThrough).getType() == HitResult.Type.MISS;
  }

  public static BlockHitResult cast(
      final BlockView world,
      final Vec3d from,
      final Vec3d to,
      final Optional<TagKey<Block>> seeThrough) {
    return BlockView.raycast(
        from,
        to,
        world,
        (view, pos) -> {
          final BlockState state = view.getBlockState(pos);
          if (seeThrough.isPresent() && state.isIn(seeThrough.get())) {
            return null;
          }
          return view.raycastBlock(from, to, pos, state.getCollisionShape(view, pos), state);
        },
        view -> {
          final Vec3d back = from.subtract(to);
          return BlockHitResult.createMissed(
              to, Direction.getFacing(back.x, back.y, back.z), BlockPos.ofFloored(to));
        });
  }
}
