package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.BashRule;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class Bashes {

  private static final Map<ServerPlayerEntity, Long> LAST =
      Collections.synchronizedMap(new WeakHashMap<>());

  private Bashes() {}

  public static boolean bash(final ServerPlayerEntity player) {
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty() || player.isSpectator()) {
      return false;
    }
    final long now = player.getServerWorld().getTime();
    if (!BashRule.ready(now, LAST.getOrDefault(player, Ticks.NEVER))) {
      return false;
    }
    LAST.put(player, now);
    player.swingHand(Hand.MAIN_HAND, true);
    GunEvents.CUE.invoker().cued(player, Hand.MAIN_HAND, GunEvents.BASH);
    target(player)
        .ifPresent(target -> strike(player, target, BashRule.damage(gun.get().spec().twoHanded())));
    return true;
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
    final Vec3d stop = block.getType() == HitResult.Type.MISS ? eye.add(reach) : block.getPos();
    final EntityHitResult hit =
        ProjectileUtil.raycast(
            player,
            eye,
            stop,
            player.getBoundingBox().stretch(reach).expand(1.0),
            candidate -> candidate != player && !candidate.isSpectator() && candidate.canHit(),
            eye.squaredDistanceTo(stop));
    if (hit == null) {
      return Optional.empty();
    }
    final Entity struck = hit.getEntity();
    return struck instanceof LivingEntity living ? Optional.of(living) : Optional.empty();
  }

  private static void strike(
      final ServerPlayerEntity player, final LivingEntity target, final float damage) {
    if (!target.damage(player.getDamageSources().playerAttack(player), damage)) {
      return;
    }
    final float yaw = player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
    target.takeKnockback(BashRule.KNOCKBACK, MathHelper.sin(yaw), -MathHelper.cos(yaw));
  }

  public static void clear() {
    LAST.clear();
  }
}
