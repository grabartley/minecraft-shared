package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.SteadyPayload;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class ScopeSway {

  record Offset(double yaw, double pitch) {}

  static final double SCOPE_ZOOM = 4.0;
  static final int PERIOD_TICKS = 80;

  private static final Breath BREATH = new Breath();
  private static long swayed;
  private static boolean told;

  private ScopeSway() {}

  static synchronized void tick(final MinecraftClient client) {
    sway(client);
    if (BREATH.holding() != told && ClientPlayNetworking.canSend(SteadyPayload.ID)) {
      told = BREATH.holding();
      ClientPlayNetworking.send(new SteadyPayload(told));
    }
  }

  private static void sway(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    if (player == null) {
      reset();
      return;
    }
    final boolean playing = !client.isPaused() && client.currentScreen == null;
    final Optional<ResolvedGun> gun =
        playing && GunInput.controls(client) ? HeldGuns.main(player) : Optional.empty();
    final double share = ClientAim.share();
    if (gun.isEmpty() || share <= 0.0 || !scoped(gun.get().stats().get(GunStat.ZOOM))) {
      BREATH.rest();
      return;
    }
    final GunStats stats = gun.get().stats();
    final boolean held =
        BREATH.tick(
            client.options.sprintKey.isPressed(),
            stats.integer(GunStat.BREATH_TICKS),
            stats.integer(GunStat.BREATH_RECOVERY_TICKS));
    if (held) {
      return;
    }
    swayed++;
    final Offset step = step(swayed, stats.get(GunStat.SWAY) * share);
    player.setYaw(player.getYaw() + (float) step.yaw());
    player.setPitch(player.getPitch() + (float) step.pitch());
  }

  static synchronized boolean steadying() {
    return BREATH.holding();
  }

  static synchronized void reset() {
    BREATH.reset();
    swayed = 0;
    told = false;
  }

  static boolean scoped(final double zoom) {
    return zoom >= SCOPE_ZOOM;
  }

  static Offset at(final long tick, final double amplitude) {
    final double turn = 2.0 * Math.PI * Math.floorMod(tick, PERIOD_TICKS) / PERIOD_TICKS;
    return new Offset(amplitude * Math.sin(turn), amplitude * 0.5 * Math.sin(2.0 * turn));
  }

  static Offset step(final long tick, final double amplitude) {
    final Offset now = at(tick, amplitude);
    final Offset before = at(tick - 1, amplitude);
    return new Offset(now.yaw() - before.yaw(), now.pitch() - before.pitch());
  }
}
