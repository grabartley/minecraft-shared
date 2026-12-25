package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.settings.GoreSettings;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.SharedConstants;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

public final class Bleeding {

  public static final TagKey<EntityType<?>> BLOODLESS =
      TagKey.of(RegistryKeys.ENTITY_TYPE, Gore.id("bloodless"));

  static final float HEALTH_PER_PULSE = 1.0F;
  static final float HEALTH_FLOOR = 2.0F;
  static final float SEAR_DAMAGE = 2.0F;
  static final float SEAR_FLOOR = 1.0F;

  private Bleeding() {}

  public static boolean bleeds(final LivingEntity entity) {
    return bleeds(GoreEvents.BLEEDS.invoker().bleeds(entity), entity.getType().isIn(BLOODLESS));
  }

  public static int bleedTicks(final LivingEntity entity) {
    return bleeds(entity)
        ? Math.max(
            0,
            GoreEvents.BLEED_TICKS.invoker().ticks(entity, bleedTicks(GoreSettingsStore.current())))
        : 0;
  }

  public static void tick(final LivingEntity entity) {
    final BodyState body = entity.getAttached(BodyAttachment.TYPE);
    if (body == null || !entity.isAlive()) {
      return;
    }
    final long now = entity.getWorld().getTime();
    if (!body.bleeding(now)
        || !pulses(body.pulseFrom(), now, GoreSettingsStore.current().bleedPulseSeconds())) {
      return;
    }
    if (GoreEvents.BLEED_PULSE.invoker().test(entity)) {
      return;
    }
    final float loss = healthLoss(entity.getHealth());
    if (loss > 0.0F) {
      entity.damage(GoreDamage.bleeding(entity.getWorld()), loss);
    }
  }

  static int bleedTicks(final GoreSettings settings) {
    return settings.bleedSeconds() * SharedConstants.TICKS_PER_SECOND;
  }

  static boolean bleeds(final TriState hooked, final boolean bloodless) {
    return hooked.orElse(!bloodless);
  }

  static boolean pulses(final long cutAt, final long now, final int pulseSeconds) {
    final long since = now - cutAt;
    return since > 0 && since % ((long) pulseSeconds * SharedConstants.TICKS_PER_SECOND) == 0;
  }

  static float healthLoss(final float health) {
    return Math.max(0.0F, Math.min(HEALTH_PER_PULSE, health - HEALTH_FLOOR));
  }

  static float searLoss(final float health) {
    return Math.max(0.0F, Math.min(SEAR_DAMAGE, health - SEAR_FLOOR));
  }
}
