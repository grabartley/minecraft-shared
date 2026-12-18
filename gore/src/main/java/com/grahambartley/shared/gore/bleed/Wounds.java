package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

public final class Wounds {

  public static final TagKey<EntityType<?>> BLOODLESS =
      TagKey.of(RegistryKeys.ENTITY_TYPE, Gore.id("bloodless"));

  private Wounds() {}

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

  public static boolean bleeding(final LivingEntity entity) {
    return Bodies.state(entity).bleeding(entity.getWorld().getTime());
  }

  public static void tick(final LivingEntity entity) {
    final BodyState body = entity.getAttached(Bodies.TYPE);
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

  public static void gash(final LivingEntity entity, final int ticks) {
    if (entity.getWorld().isClient() || ticks <= 0 || !bleeds(entity)) {
      return;
    }
    entity.setAttached(Bodies.TYPE, Bodies.state(entity).gash(entity.getWorld().getTime(), ticks));
  }

  public static void closeGash(final LivingEntity entity) {
    final BodyState body = entity.getAttached(Bodies.TYPE);
    final long now = entity.getWorld().getTime();
    if (body == null || entity.getWorld().isClient() || !body.gashed(now)) {
      return;
    }
    entity.setAttached(Bodies.TYPE, body.closeGash(now));
  }

  public static boolean close(final LivingEntity entity) {
    final BodyState body = Bodies.state(entity);
    final long now = entity.getWorld().getTime();
    if (entity.getWorld().isClient() || !body.bleeding(now)) {
      return false;
    }
    entity.setAttached(Bodies.TYPE, body.closeWounds(now));
    return true;
  }
}
