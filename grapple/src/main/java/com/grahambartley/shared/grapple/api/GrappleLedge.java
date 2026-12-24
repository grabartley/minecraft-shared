package com.grahambartley.shared.grapple.api;

import com.grahambartley.shared.grapple.pull.Ledges;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public record GrappleLedge(BlockPos block, Vec3d edge, Vec3d standing) {

  public GrappleLedge {
    block = block.toImmutable();
  }

  public static Optional<GrappleLedge> lookedAt(final PlayerEntity player, final double range) {
    return Ledges.lookedAt(player, range);
  }
}
