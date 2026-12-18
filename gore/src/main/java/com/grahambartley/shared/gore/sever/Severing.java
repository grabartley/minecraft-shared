package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import com.grahambartley.shared.gore.spray.Sprays;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.DynamicRegistryManager;

public final class Severing {

  private Severing() {}

  public static void register() {
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (entity, source, base, taken, blocked) -> {
          if (!blocked && taken > 0.0F) {
            onHit(entity, source, BlowReading.read(source, entity), taken);
          }
        });
  }

  public static SeverRules.Victim victim(final LivingEntity victim) {
    final BodyState body = Bodies.state(victim);
    return new SeverRules.Victim(
        BodyRuleData.rule(victim),
        victim instanceof PlayerEntity,
        victim.getMaxHealth(),
        victim.getHealth(),
        GoreEvents.STAGGERED.invoker().test(victim),
        body.cutRecently(victim.getWorld().getTime(), SeverRules.CUT_COOLDOWN_TICKS));
  }

  public static boolean pvp(final LivingEntity victim) {
    return victim.getServer() == null || victim.getServer().isPvpEnabled();
  }

  public static void onHit(
      final LivingEntity victim, final DamageSource source, final Blow blow, final float taken) {
    if (victim.getWorld().isClient()
        || !SeverRules.severs(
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
