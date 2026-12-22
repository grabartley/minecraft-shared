package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.rule.Blend;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class HolderSpeed {

  static final Identifier MODIFIER = Guns.id("holder_speed");

  private HolderSpeed() {}

  public static void tick(final LivingEntity holder) {
    if (holder.getWorld().isClient()) {
      return;
    }
    final EntityAttributeInstance speed =
        holder.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
    if (speed == null) {
      return;
    }
    final Optional<Double> wanted = change(slowest(holder) * aimed(holder));
    final EntityAttributeModifier current = speed.getModifier(MODIFIER);
    if (current != null && wanted.isPresent() && current.value() == wanted.get()) {
      return;
    }
    if (current != null) {
      speed.removeModifier(MODIFIER);
    }
    wanted.ifPresent(
        value ->
            speed.addTemporaryModifier(
                new EntityAttributeModifier(
                    MODIFIER, value, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)));
  }

  static Optional<Double> change(final double factor) {
    return factor == 1.0 ? Optional.empty() : Optional.of(factor - 1.0);
  }

  static double aimed(final double aimedSpeed, final double aimShare) {
    return Blend.between(1.0, aimedSpeed, aimShare);
  }

  private static double aimed(final LivingEntity holder) {
    final double share = holder instanceof PlayerEntity ? Aims.share(holder) : 0.0;
    return share <= 0.0
        ? 1.0
        : HeldGuns.main(holder)
            .map(gun -> aimed(gun.stats().get(GunStat.AIMED_SPEED), share))
            .orElse(1.0);
  }

  private static double slowest(final LivingEntity holder) {
    double slowest = 1.0;
    for (final Hand hand : Hand.values()) {
      if (holder.getStackInHand(hand).getItem() instanceof GunItem) {
        slowest =
            Math.min(
                slowest,
                ResolvedGun.of(holder, hand, holder.getStackInHand(hand))
                    .map(resolved -> resolved.stats().get(GunStat.HOLDER_SPEED))
                    .orElse(1.0));
      }
    }
    return slowest;
  }
}
