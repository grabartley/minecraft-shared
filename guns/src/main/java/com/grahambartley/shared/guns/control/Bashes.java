package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.fire.Rays;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class Bashes {

  private static final int COOLDOWN_TICKS = 20;

  private static final PerHolder<ServerPlayerEntity, Long> LAST = new PerHolder<>();

  private Bashes() {}

  public static boolean bash(final ServerPlayerEntity player) {
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty()
        || player.isSpectator()
        || !GunEvents.MAY_HANDLE
            .invoker()
            .mayHandle(player, player.getMainHandStack(), GunEvents.Handling.BASH)) {
      return false;
    }
    final long now = player.getServerWorld().getTime();
    if (!ready(now, LAST.get(player).orElse(Ticks.NEVER))) {
      return false;
    }
    LAST.put(player, now);
    if (!GunActions.play(player, Hand.MAIN_HAND, gun.get().spec(), GunClip.BASH)) {
      player.swingHand(Hand.MAIN_HAND, true);
    }
    GunEvents.CUE.invoker().cued(player, Hand.MAIN_HAND, GunEvents.BASH);
    target(player)
        .ifPresent(
            target ->
                target.damage(
                    player.getDamageSources().playerAttack(player),
                    (float) gun.get().stats().get(GunStat.BASH_DAMAGE)));
    return true;
  }

  static boolean ready(final long now, final long lastBash) {
    return now - lastBash >= COOLDOWN_TICKS;
  }

  static Optional<LivingEntity> target(final ServerPlayerEntity player) {
    final Vec3d eye = player.getEyePos();
    final Vec3d reach = player.getRotationVector().multiply(player.getEntityInteractionRange());
    final BlockHitResult block =
        player
            .getServerWorld()
            .raycast(
                new RaycastContext(
                    eye,
                    eye.add(reach),
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    player));
    final EntityHitResult hit = Rays.firstEntity(player, eye, Rays.stop(block, eye.add(reach)));
    if (hit == null) {
      return Optional.empty();
    }
    final Entity struck = hit.getEntity();
    return struck instanceof LivingEntity living ? Optional.of(living) : Optional.empty();
  }
}
