package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.effect.Creatures;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.HitMarkPayload;
import com.grahambartley.shared.guns.rule.HitMark;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

final class HitMarks {

  record Before(LivingEntity target, float health, boolean alive) {

    Optional<HitMark> after(final boolean tookLastHealth, final boolean head) {
      return HitMark.of(
          alive, HitMarks.alive(target), tookLastHealth || HitMarks.health(target) < health, head);
    }
  }

  private HitMarks() {}

  static Optional<Before> before(@Nullable final Entity shooter, final Entity target) {
    final Entity whole = target instanceof EnderDragonPart part ? part.owner : target;
    return shooter instanceof ServerPlayerEntity player && Creatures.counts(whole, player)
        ? Optional.of((LivingEntity) whole)
            .map(living -> new Before(living, health(living), alive(living)))
        : Optional.empty();
  }

  static void show(@Nullable final Entity shooter, final HitMark mark, final FeelSounds sounds) {
    if (shooter instanceof ServerPlayerEntity player) {
      GunNetworking.send(player, new HitMarkPayload(mark, sounds.mark(mark)));
    }
  }

  private static boolean alive(final LivingEntity target) {
    return target.isAlive()
        && !(target instanceof EnderDragonEntity dragon
            && dragon.getPhaseManager().getCurrent().getType() == PhaseType.DYING);
  }

  private static float health(final LivingEntity target) {
    return target.getHealth() + target.getAbsorptionAmount();
  }
}
