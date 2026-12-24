package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.MuzzleSmoke;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.OwnSmokePayload;
import com.grahambartley.shared.guns.network.WispPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

final class MuzzleSmokes {

  static final double WISP_SEEN_FROM = 32.0;
  static final int MISFIRE_PUFFS = 2;
  static final double PUFF_SPREAD = 0.05;
  static final double PUFF_SPEED = 0.01;

  private MuzzleSmokes() {}

  static void shot(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final MuzzlePoints muzzle,
      final ResolvedGun gun) {
    final double width = gun.stats().get(GunStat.FLASH_WIDTH);
    final int smoke = gun.stats().integer(GunStat.SMOKE);
    burst(world, ParticleTypes.LAVA, muzzle, MuzzleFlashes.sparks(gun.stats()), width, width, 0.0);
    if (smoke > 0 && gun.effects().muzzleSmoke().orElse(MuzzleSmoke.PUFF) == MuzzleSmoke.WISP) {
      GunNetworking.sendNear(
          world,
          muzzle.onBody(),
          WISP_SEEN_FROM,
          new WispPayload(shooter.getId(), hand == Hand.MAIN_HAND, gun.spec().looks().barrel()));
      return;
    }
    burst(world, ParticleTypes.LARGE_SMOKE, muzzle, smoke, width * 3.0, width * 2.0, PUFF_SPEED);
    burst(world, ParticleTypes.POOF, muzzle, smoke, width * 2.0, width * 2.0, PUFF_SPEED * 2.0);
  }

  static void misfire(final ServerWorld world, final MuzzlePoints muzzle) {
    burst(world, ParticleTypes.SMOKE, muzzle, MISFIRE_PUFFS, PUFF_SPREAD, PUFF_SPREAD, PUFF_SPEED);
  }

  private static void burst(
      final ServerWorld world,
      final ParticleEffect particle,
      final MuzzlePoints muzzle,
      final int count,
      final double width,
      final double height,
      final double speed) {
    if (count <= 0) {
      return;
    }
    for (final ServerPlayerEntity viewer : world.getPlayers()) {
      final Vec3d at = muzzle.seenBy(viewer);
      if (viewer == muzzle.holder() && ServerPlayNetworking.canSend(viewer, OwnSmokePayload.ID)) {
        ServerPlayNetworking.send(
            viewer,
            new OwnSmokePayload(
                new ParticleS2CPacket(
                    particle,
                    false,
                    at.x,
                    at.y,
                    at.z,
                    (float) width,
                    (float) height,
                    (float) width,
                    (float) speed,
                    count)));
      } else {
        world.spawnParticles(
            viewer, particle, false, at.x, at.y, at.z, count, width, height, width, speed);
      }
    }
  }
}
