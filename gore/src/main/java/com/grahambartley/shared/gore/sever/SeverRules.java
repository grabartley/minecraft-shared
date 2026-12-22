package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyRule;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.settings.GoreSettings;
import java.util.Optional;

public final class SeverRules {

  public static final long CUT_COOLDOWN_TICKS = 200L;

  private SeverRules() {}

  public record Victim(
      BodyRule rule,
      boolean player,
      float maxHealth,
      float health,
      boolean staggered,
      boolean cutRecently,
      boolean allowed) {}

  public static boolean severs(
      final GoreSettings settings,
      final Victim victim,
      final Blow blow,
      final boolean byPlayer,
      final boolean pvp,
      final float taken,
      final double roll) {
    return victim.health() > 0.0F && lands(settings, victim, blow, byPlayer, pvp, taken, roll);
  }

  public static boolean beheads(
      final GoreSettings settings,
      final Victim victim,
      final Blow blow,
      final boolean byPlayer,
      final boolean pvp,
      final float taken,
      final double roll) {
    return victim.health() <= 0.0F && lands(settings, victim, blow, byPlayer, pvp, taken, roll);
  }

  public static boolean headOff(
      final Optional<BodyPart> aimed, final BodyState body, final boolean totemSaves) {
    return !totemSaves
        && aimed.filter(BodyPart.HEAD::equals).isPresent()
        && !body.missing(BodyPart.HEAD);
  }

  static boolean lands(
      final GoreSettings settings,
      final Victim victim,
      final Blow blow,
      final boolean byPlayer,
      final boolean pvp,
      final float taken,
      final double roll) {
    return mayLosePart(settings, victim, byPlayer, pvp)
        && cuts(blow, taken, share(settings.massiveBlow(), victim.maxHealth()))
        && taken >= share(settings.strongBlow(), victim.maxHealth())
        && open(victim, share(settings.badlyHurt(), victim.maxHealth()))
        && lucky(victim, settings.severChance() / 100.0, roll);
  }

  public static boolean takes(
      final GoreSettings settings,
      final Victim victim,
      final boolean byPlayer,
      final boolean pvp,
      final double chance,
      final double roll) {
    return mayLosePart(settings, victim, byPlayer, pvp)
        && (victim.staggered() || !victim.rule().onlyWhenStaggered())
        && lucky(victim, chance, roll);
  }

  static boolean lucky(final Victim victim, final double chance, final double roll) {
    return roll < chance * victim.rule().chanceScale();
  }

  public static Optional<BodyPart> part(
      final Optional<BodyPart> aimed, final BodyState body, final BodyZones zones) {
    return aimed.filter(part -> zones.severable(part, body));
  }

  public static boolean mayLosePart(
      final GoreSettings settings, final Victim victim, final boolean byPlayer, final boolean pvp) {
    return settings.enabled()
        && victim.allowed()
        && maimable(settings, victim, byPlayer, pvp)
        && !victim.cutRecently();
  }

  static boolean maimable(
      final GoreSettings settings, final Victim victim, final boolean byPlayer, final boolean pvp) {
    if (victim.player()) {
      return settings.playersMaimed() && (!byPlayer || pvp);
    }
    return victim.rule().maimable();
  }

  static boolean cuts(final Blow blow, final float taken, final float massive) {
    return !blow.barred() && (blow.severing() || taken >= massive);
  }

  static boolean open(final Victim victim, final float badlyHurt) {
    return victim.staggered()
        || (!victim.rule().onlyWhenStaggered() && victim.health() < badlyHurt);
  }

  static float share(final int percent, final float maxHealth) {
    return maxHealth * percent / 100.0F;
  }
}
