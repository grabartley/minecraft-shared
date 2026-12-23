package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunLooks;
import com.grahambartley.shared.guns.network.FlashPayload;
import com.grahambartley.shared.guns.network.GunNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class MuzzleFlashes {

  static final double SEEN_FROM = 128.0;

  private MuzzleFlashes() {}

  static boolean seen(final GunStats stats) {
    return stats.flag(GunStat.FLASH) && !stats.flag(GunStat.SUPPRESSED);
  }

  static int sparks(final GunStats stats) {
    return seen(stats) ? stats.integer(GunStat.SPARKS) : 0;
  }

  static void flash(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final Vec3d muzzle,
      final GunLooks looks,
      final GunStats stats) {
    if (!seen(stats)) {
      return;
    }
    MuzzleFlashBlock.flash(world, BlockPos.ofFloored(muzzle));
    GunNetworking.sendNear(
        world,
        muzzle,
        SEEN_FROM,
        new FlashPayload(
            shooter.getId(),
            hand == Hand.MAIN_HAND,
            looks.flashTexture(),
            looks.barrel(),
            (float) stats.get(GunStat.FLASH_SIZE)));
  }
}
