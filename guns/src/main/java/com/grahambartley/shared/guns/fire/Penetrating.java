package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Penetrating {

  public record Pass(BlockPos pos, Vec3d at) {}

  public record Cast(BlockHitResult hit, List<Pass> passes) {}

  private Penetrating() {}

  public static Cast cast(
      final World world,
      final RaycastContext context,
      final int most,
      final Set<BlockPos> passedBefore) {
    final Vec3d start = context.getStart();
    final Vec3d end = context.getEnd();
    final List<Pass> passes = new ArrayList<>();
    final BlockHitResult hit =
        BlockView.raycast(
            start,
            end,
            context,
            (raycast, pos) -> {
              if (passedBefore.contains(pos)) {
                return null;
              }
              final BlockState state = world.getBlockState(pos);
              final VoxelShape shape = raycast.getBlockShape(state, world, pos);
              final BlockHitResult struck = world.raycastBlock(start, end, pos, shape, state);
              if (struck == null) {
                return null;
              }
              if (passes(
                  state.isIn(GunTags.PENETRABLE), passedBefore.size() + passes.size(), most)) {
                passes.add(new Pass(pos.toImmutable(), struck.getPos()));
                return null;
              }
              return struck;
            },
            Penetrating::missed);
    return new Cast(hit, List.copyOf(passes));
  }

  public static List<Pass> before(final List<Pass> passes, final Vec3d from, final double stop) {
    return passes.stream().filter(pass -> pass.at().distanceTo(from) < stop).toList();
  }

  static BlockHitResult missed(final RaycastContext context) {
    final Vec3d end = context.getEnd();
    final Vec3d back = context.getStart().subtract(end);
    return BlockHitResult.createMissed(
        end, Direction.getFacing(back.x, back.y, back.z), BlockPos.ofFloored(end));
  }

  static boolean passes(final boolean penetrable, final int passed, final int most) {
    return penetrable && passed < most;
  }
}
