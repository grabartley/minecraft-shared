package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.effect.Creatures;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.HitMarkPayload;
import com.grahambartley.shared.guns.rule.HitMark;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

final class HitMarks {

  record Before(LivingEntity target, float health) {

    Optional<HitMark> after(final boolean head) {
      return HitMark.of(health, HitMarks.health(target), target.isAlive(), head);
    }
  }

  private HitMarks() {}

  static Optional<Before> before(@Nullable final Entity shooter, final Entity target) {
    final Entity whole = target instanceof EnderDragonPart part ? part.owner : target;
    return shooter instanceof ServerPlayerEntity player && Creatures.counts(whole, player)
        ? Optional.of(new Before((LivingEntity) whole, health((LivingEntity) whole)))
        : Optional.empty();
  }

  static void show(@Nullable final Entity shooter, final HitMark mark, final FeelSounds sounds) {
    if (shooter instanceof ServerPlayerEntity player) {
      GunNetworking.send(player, new HitMarkPayload(mark, sounds.mark(mark)));
    }
  }

  private static float health(final LivingEntity target) {
    return target.getHealth() + target.getAbsorptionAmount();
  }
}
