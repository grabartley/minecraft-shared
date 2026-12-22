package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class LoweredGun {

  static final int LOWER_TICKS = 3;
  static final float LOWERED_EQUIP = 0.6F;

  private static float share;
  private static float before;

  private LoweredGun() {}

  static synchronized void tick(final MinecraftClient client) {
    before = share;
    final ClientPlayerEntity player = client.player;
    final Optional<ResolvedGun> gun =
        player == null || player.isSpectator() ? Optional.empty() : HeldGuns.main(player);
    if (gun.isEmpty()) {
      share = 0.0F;
      before = 0.0F;
      return;
    }
    final int rising = Math.max(1, gun.get().stats().integer(GunStat.SPRINT_TO_FIRE_TICKS));
    share = step(share, !GunReadiness.sprintReady(player, gun.get().stats()), rising);
  }

  public static synchronized float equip(final float equipProgress, final float tickDelta) {
    return Math.max(equipProgress, MathHelper.lerp(tickDelta, before, share) * LOWERED_EQUIP);
  }

  static float step(final float share, final boolean lowered, final int rising) {
    return lowered
        ? Math.min(1.0F, share + 1.0F / LOWER_TICKS)
        : Math.max(0.0F, share - 1.0F / rising);
  }

  static synchronized void reset() {
    share = 0.0F;
    before = 0.0F;
  }
}
