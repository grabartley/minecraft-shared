package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyRule;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.api.Sprays;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.DynamicRegistryManager;

public final class Severing {

  private Severing() {}

  public static SeverRules.Victim victim(final LivingEntity victim) {
    final BodyState body = Bodies.state(victim);
    return new SeverRules.Victim(
        BodyRule.of(victim),
        victim instanceof PlayerEntity,
        victim.getMaxHealth(),
        victim.getHealth(),
        GoreEvents.STAGGERED.invoker().test(victim),
        body.cutRecently(victim.getWorld().getTime(), SeverRules.CUT_COOLDOWN_TICKS),
        GoreEvents.MAY_LOSE_PART.invoker().test(victim));
  }

  public static boolean pvp(final LivingEntity victim) {
    return victim.getServer() == null || victim.getServer().isPvpEnabled();
  }

  public static void onHit(
      final LivingEntity victim, final DamageSource source, final Blow blow, final float taken) {
    if (!SeverRules.severs(
        GoreSettingsStore.current(),
        victim(victim),
        blow,
        source.getAttacker() instanceof PlayerEntity,
        pvp(victim),
        taken,
        victim.getRandom().nextDouble())) {
      return;
    }
    final DynamicRegistryManager registries = victim.getWorld().getRegistryManager();
    final BodyZones zones = BodyZoneData.zones(registries);
    SeverRules.part(
            BlowAim.aimed(victim, source, zones, victim.getRandom()), Bodies.state(victim), zones)
        .ifPresent(part -> Bodies.sever(victim, part, Sprays.yaw(victim, source)));
  }
}
