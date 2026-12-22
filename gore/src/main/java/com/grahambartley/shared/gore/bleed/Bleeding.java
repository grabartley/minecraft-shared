package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

public final class Bleeding {

  public static final TagKey<EntityType<?>> BLOODLESS =
      TagKey.of(RegistryKeys.ENTITY_TYPE, Gore.id("bloodless"));

  private Bleeding() {}

  public static boolean bleeds(final LivingEntity entity) {
    return BleedRules.bleeds(
        GoreEvents.BLEEDS.invoker().bleeds(entity), entity.getType().isIn(BLOODLESS));
  }

  public static int bleedTicks(final LivingEntity entity) {
    return bleeds(entity)
        ? Math.max(
            0,
            GoreEvents.BLEED_TICKS
                .invoker()
                .ticks(entity, BleedRules.bleedTicks(GoreSettingsStore.current())))
        : 0;
  }

  public static void tick(final LivingEntity entity) {
    final BodyState body = entity.getAttached(BodyAttachment.TYPE);
    if (body == null || !entity.isAlive()) {
      return;
    }
    final long now = entity.getWorld().getTime();
    if (!body.bleeding(now)
        || !BleedRules.pulses(
            body.pulseFrom(), now, GoreSettingsStore.current().bleedPulseSeconds())) {
      return;
    }
    if (GoreEvents.BLEED_PULSE.invoker().test(entity)) {
      return;
    }
    final float loss = BleedRules.healthLoss(entity.getHealth());
    if (loss > 0.0F) {
      entity.damage(GoreDamage.bleeding(entity.getWorld()), loss);
    }
  }
}
