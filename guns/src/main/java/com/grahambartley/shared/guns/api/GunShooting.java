package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.reload.Reloading;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;

public final class GunShooting {

  public enum Outcome {
    NOT_READY,
    BLOCKED,
    JAMMED,
    MISFIRE,
    FIRED
  }

  private GunShooting() {}

  public static Outcome fire(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final float leastSpread,
      @Nullable final LivingEntity target) {
    return Shooting.fire(world, shooter, hand, shooter.getStackInHand(hand), leastSpread, target);
  }

  public static boolean ready(final LivingEntity holder, final Hand hand) {
    return ready(holder, hand, holder.getStackInHand(hand));
  }

  public static boolean ready(final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return working(holder, hand, gun)
        .filter(resolved -> GunReadiness.ready(holder, hand, resolved.stats()))
        .isPresent();
  }

  public static boolean loaded(final LivingEntity holder, final Hand hand) {
    return working(holder, hand, holder.getStackInHand(hand)).isPresent();
  }

  private static Optional<ResolvedGun> working(
      final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return ResolvedGun.of(holder, hand, gun)
        .filter(resolved -> !resolved.blocked())
        .filter(resolved -> !GunComponents.state(gun).jammed())
        .filter(resolved -> ReloadPlan.fireable(resolved.spec(), GunComponents.state(gun)));
  }

  public static boolean aiming(final PlayerEntity player) {
    return Aims.aiming(player);
  }

  public static void aim(final PlayerEntity player, final boolean aiming) {
    Aims.want(player, aiming);
  }

  public static boolean canReload(final LivingEntity holder, final Hand hand) {
    return Reloader.canStart(holder, hand, holder.getStackInHand(hand));
  }

  public static boolean startReload(final LivingEntity holder, final Hand hand) {
    return Reloading.start(holder, hand);
  }

  public static boolean reloading(final LivingEntity holder) {
    return Reloading.reloading(holder);
  }

  public static void stopReloading(final LivingEntity holder) {
    Reloading.stopReloading(holder);
  }

  public static Optional<GunEvents.Hit> hit(final DamageSource source) {
    return source.getSource() instanceof BulletEntity bullet ? bullet.landing() : Optional.empty();
  }

  public static boolean piercesShields(final DamageSource source) {
    return BulletEntity.piercesShields(source);
  }

  public static Optional<ItemStack> round(final Entity projectile) {
    return projectile instanceof BulletEntity bullet
        ? Optional.of(bullet.getItemStack().copy())
        : Optional.empty();
  }
}
