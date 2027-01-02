package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import com.grahambartley.shared.gore.sever.BlowAim;
import com.grahambartley.shared.gore.sever.BlowReading;
import com.grahambartley.shared.gore.sever.BodyZoneData;
import com.grahambartley.shared.gore.sever.SeverRules;
import com.grahambartley.shared.gore.sever.Severing;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

public final class Blows {

  private Blows() {}

  public static Optional<BodyPart> aimed(final LivingEntity victim, final DamageSource source) {
    return BlowAim.aimed(
        victim,
        source,
        BodyZoneData.zones(victim.getWorld().getRegistryManager()),
        victim.getRandom());
  }

  public static boolean mayTakePart(final LivingEntity victim, final DamageSource source) {
    return SeverRules.mayLosePart(
        GoreSettingsStore.current(),
        Severing.victim(victim),
        source.getAttacker() instanceof PlayerEntity,
        Severing.pvp(victim));
  }

  public static boolean cut(
      final LivingEntity victim,
      final DamageSource source,
      final BodyPart part,
      final double chance) {
    final boolean cut =
        !victim.getWorld().isClient()
            && !Bodies.missing(victim, part)
            && SeverRules.takes(
                GoreSettingsStore.current(),
                Severing.victim(victim),
                source.getAttacker() instanceof PlayerEntity,
                Severing.pvp(victim),
                chance,
                victim.getRandom().nextDouble());
    if (cut) {
      Bodies.sever(victim, part, Sprays.yaw(victim, source));
    }
    return cut;
  }

  public static boolean beheads(
      final LivingEntity victim, final DamageSource source, final float taken) {
    return !victim.isHolding(Items.TOTEM_OF_UNDYING) && takesHead(victim, source, taken);
  }

  public static boolean takesHead(
      final LivingEntity victim, final DamageSource source, final float taken) {
    return SeverRules.beheads(
            GoreSettingsStore.current(),
            Severing.victim(victim),
            BlowReading.read(source, victim),
            source.getAttacker() instanceof PlayerEntity,
            Severing.pvp(victim),
            taken,
            victim.getRandom().nextDouble())
        && SeverRules.headOff(aimed(victim, source), Bodies.state(victim));
  }
}
