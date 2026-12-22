package com.grahambartley.shared.guns.fire;

import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class BlockChips {

  private BlockChips() {}

  static void chip(
      final ServerWorld world,
      final BlockPos pos,
      final Vec3d at,
      final int count,
      final double spread,
      final double speed) {
    world.spawnParticles(
        new BlockStateParticleEffect(ParticleTypes.BLOCK, world.getBlockState(pos)),
        at.x,
        at.y,
        at.z,
        count,
        spread,
        spread,
        spread,
        speed);
  }
}
