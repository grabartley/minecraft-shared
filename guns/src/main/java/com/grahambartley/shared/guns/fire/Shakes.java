package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.ShakePayload;
import com.grahambartley.shared.guns.rule.Shake;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class Shakes {

  private Shakes() {}

  static void shot(final ServerPlayerEntity player, final GunStats stats) {
    shake(player, Shake.shot(stats.get(GunStat.RECOIL), stats.get(GunStat.SHAKE)));
  }

  public static void blast(final ServerWorld world, final Vec3d at, final double power) {
    for (final ServerPlayerEntity player : world.getPlayers()) {
      shake(player, Shake.blast(player.getEyePos().distanceTo(at), power));
    }
  }

  private static void shake(final ServerPlayerEntity player, final Shake shake) {
    if (!shake.still()) {
      GunNetworking.send(player, new ShakePayload(shake));
    }
  }
}
