package com.grahambartley.shared.gore.sever;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyRule;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Cutting;
import com.grahambartley.shared.gore.settings.GoreSetting;
import com.grahambartley.shared.gore.settings.GoreSettings;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SeverRulesTest {

  private static final GoreSettings DEFAULTS = GoreSettings.DEFAULT;
  private static final Blow SWORD = new Blow(true, false, false);
  private static final Blow CLUB = new Blow(false, false, false);
  private static final Blow STAKE = new Blow(false, true, false);
  private static final BodyRule PLAIN =
      new BodyRule(true, false, 1.0F, Cutting.WEAPON, false, false);
  private static final BodyRule LEADER = new BodyRule(true, true, 0.5F, Cutting.ALL, false, false);

  private static SeverRules.Victim hunter(final float health, final boolean staggered) {
    return new SeverRules.Victim(PLAIN, false, 40.0F, health, staggered, false, true);
  }

  @ParameterizedTest(name = "health {0}, staggered {1}, dealt {2}, roll {3}: {4}")
  @CsvSource({
    "10, false, 10, 0.1, true",
    "10, false, 6, 0.1, true",
    "13.9, false, 8, 0.1, true",
    "14, false, 8, 0.1, false",
    "30, true, 8, 0.1, true",
    "30, false, 8, 0.1, false",
    "10, false, 5.9, 0.1, false",
    "10, false, 10, 0.15, false",
    "10, false, 10, 0.149, true",
    "0, false, 10, 0.0, false"
  })
  @DisplayName("a sword cuts only a living open foe, with a strong blow and a lucky roll")
  void sword(
      final float health,
      final boolean staggered,
      final float taken,
      final double roll,
      final boolean severs) {
    assertEquals(
        severs,
        SeverRules.severs(DEFAULTS, hunter(health, staggered), SWORD, true, true, taken, roll));
  }

  @ParameterizedTest(name = "health {0}, staggered {1}, roll {2}: {3}")
  @CsvSource({
    "2, false, 0.0, false",
    "30, true, 0.0, true",
    "2, true, 0.07, true",
    "2, true, 0.075, false",
    "2, true, 0.1, false"
  })
  @DisplayName("a lord or veteran is cut only while staggered, and half as often")
  void leader(
      final float health, final boolean staggered, final double roll, final boolean severs) {
    final SeverRules.Victim lord =
        new SeverRules.Victim(LEADER, false, 40.0F, health, staggered, false, true);
    assertEquals(severs, SeverRules.severs(DEFAULTS, lord, SWORD, true, true, 10.0F, roll));
  }

  @ParameterizedTest(name = "dealt {0}: {1}")
  @CsvSource({"19.9, false", "20, true", "39, true"})
  @DisplayName("a blow with no blade cuts only when it is massive")
  void massiveClub(final float taken, final boolean severs) {
    assertEquals(
        severs, SeverRules.severs(DEFAULTS, hunter(1.0F, true), CLUB, true, true, taken, 0.0));
  }

  @ParameterizedTest(name = "dealt {0}")
  @CsvSource({"8", "20", "39"})
  @DisplayName("a stake never cuts, however hard it lands")
  void stakeNever(final float taken) {
    assertEquals(
        false, SeverRules.severs(DEFAULTS, hunter(1.0F, true), STAKE, true, true, taken, 0.0));
  }

  @ParameterizedTest(name = "maimable {0}, player {1}, players maimed {2}, by player {3}, pvp {4}")
  @CsvSource({
    "true, false, true, true, false, true",
    "false, false, true, true, true, false",
    "false, true, true, false, false, true",
    "false, true, false, false, true, false",
    "false, true, true, true, false, false",
    "false, true, true, true, true, true"
  })
  @DisplayName(
      "only maimable mobs and players lose parts, and a player's blow on a player needs PvP")
  void whoCanBeMaimed(
      final boolean maimable,
      final boolean player,
      final boolean playersMaimed,
      final boolean byPlayer,
      final boolean pvp,
      final boolean severs) {
    final GoreSettings settings = new GoreSettings(true, playersMaimed, 25, 20, 50, 35, 60, 3);
    final SeverRules.Victim victim =
        new SeverRules.Victim(
            new BodyRule(maimable, false, 1.0F, Cutting.WEAPON, false, false),
            player,
            20.0F,
            2.0F,
            false,
            false,
            true);
    assertEquals(severs, SeverRules.severs(settings, victim, SWORD, byPlayer, pvp, 10.0F, 0.0));
  }

  @ParameterizedTest(name = "enabled {0}, cut recently {1}: {2}")
  @CsvSource({"true, false, true", "false, false, false", "true, true, false"})
  @DisplayName("the switch and the cooldown both stop a cut")
  void switchAndCooldown(final boolean enabled, final boolean recent, final boolean severs) {
    final GoreSettings settings = new GoreSettings(enabled, true, 25, 20, 50, 35, 60, 3);
    final SeverRules.Victim victim =
        new SeverRules.Victim(PLAIN, false, 40.0F, 5.0F, false, recent, true);
    assertEquals(severs, SeverRules.severs(settings, victim, SWORD, true, true, 10.0F, 0.0));
  }

  @ParameterizedTest(name = "aimed {0}, already lost {1}: {2}")
  @CsvSource({
    "LEFT_ARM, , LEFT_ARM",
    "LEFT_ARM, LEFT_ARM, ",
    "RIGHT_LEG, LEFT_ARM, RIGHT_LEG",
    "RIGHT_LEG, LEFT_LEG, RIGHT_LEG",
    "LEFT_LEG, LEFT_LEG, ",
    "HEAD, , ",
    ", , "
  })
  @DisplayName("the trunk, the head and a part already gone sever nothing, but a second leg does")
  void part(final BodyPart aimed, final BodyPart lost, final BodyPart expected) {
    final BodyState body = lost == null ? BodyState.WHOLE : BodyState.WHOLE.cut(lost, 0L, 0);
    assertEquals(
        Optional.ofNullable(expected),
        SeverRules.part(Optional.ofNullable(aimed), body, BodyZones.DEFAULT));
  }

  @ParameterizedTest(name = "health after {0}, staggered {1}, dealt {2}, roll {3}: {4}")
  @CsvSource({
    "0, false, 10, 0.1, true",
    "-4, false, 10, 0.1, true",
    "0, false, 5.9, 0.1, false",
    "0, false, 10, 0.15, false",
    "1, false, 10, 0.0, false",
    "10, true, 10, 0.0, false"
  })
  @DisplayName("a head comes off only on the blow that would have killed or downed anyway")
  void beheads(
      final float health,
      final boolean staggered,
      final float taken,
      final double roll,
      final boolean beheads) {
    assertEquals(
        beheads,
        SeverRules.beheads(DEFAULTS, hunter(health, staggered), SWORD, true, true, taken, roll));
  }

  @ParameterizedTest(name = "dealt {0}: {1}")
  @CsvSource({"8", "20", "39"})
  @DisplayName("a stake never takes a head, however hard it lands")
  void stakeNeverBeheads(final float taken) {
    assertEquals(
        false, SeverRules.beheads(DEFAULTS, hunter(0.0F, true), STAKE, true, true, taken, 0.0));
  }

  @ParameterizedTest(name = "staggered {0}, roll {1}: {2}")
  @CsvSource({"false, 0.0, false", "true, 0.07, true", "true, 0.075, false"})
  @DisplayName("a lord loses his head only while staggered, and half as often")
  void leaderBeheads(final boolean staggered, final double roll, final boolean beheads) {
    final SeverRules.Victim lord =
        new SeverRules.Victim(LEADER, false, 40.0F, 0.0F, staggered, false, true);
    assertEquals(beheads, SeverRules.beheads(DEFAULTS, lord, SWORD, true, true, 10.0F, roll));
  }

  @ParameterizedTest(name = "aimed {0}, already lost {1}, a totem saves {2}: {3}")
  @CsvSource({
    "HEAD, , false, true",
    "HEAD, LEFT_ARM, false, true",
    "HEAD, HEAD, false, false",
    "HEAD, , true, false",
    "LEFT_ARM, , false, false",
    ", , false, false"
  })
  @DisplayName(
      "only a blow aimed at a head still on its shoulders takes it, and a saving totem keeps it")
  void headOff(
      final BodyPart aimed, final BodyPart lost, final boolean totemSaves, final boolean off) {
    final BodyState body = lost == null ? BodyState.WHOLE : BodyState.WHOLE.cut(lost, 0L, 0);
    assertEquals(off, SeverRules.headOff(Optional.ofNullable(aimed), body, totemSaves));
  }

  @ParameterizedTest(name = "chance {0}, roll {1}: {2}")
  @CsvSource({"0, 0.0, false", "100, 0.999, true", "40, 0.39, true", "40, 0.4, false"})
  @DisplayName("the chance to sever setting sets how often a blow that meets every rule cuts")
  void chance(final int chance, final double roll, final boolean severs) {
    assertEquals(
        severs,
        SeverRules.severs(
            DEFAULTS.with(GoreSetting.SEVER_CHANCE, chance),
            hunter(10.0F, false),
            SWORD,
            true,
            true,
            10.0F,
            roll));
  }

  @ParameterizedTest(name = "scale {0}, roll {1}: {2}")
  @CsvSource({"0, 0.0, false", "0.5, 0.07, true", "0.5, 0.075, false", "2, 0.29, true"})
  @DisplayName("a body's own chance scale sets how often it is cut, and at zero it never is")
  void chanceScale(final float scale, final double roll, final boolean severs) {
    final SeverRules.Victim victim =
        new SeverRules.Victim(
            new BodyRule(true, false, scale, Cutting.WEAPON, false, false),
            false,
            40.0F,
            5.0F,
            false,
            false,
            true);
    assertEquals(severs, SeverRules.severs(DEFAULTS, victim, SWORD, true, true, 10.0F, roll));
  }

  @ParameterizedTest(name = "allowed {0}")
  @CsvSource({"true", "false"})
  @DisplayName("a body a mod protects loses no part to any kind of cut")
  void allowed(final boolean allowed) {
    final SeverRules.Victim living =
        new SeverRules.Victim(PLAIN, false, 40.0F, 5.0F, false, false, allowed);
    final SeverRules.Victim killed =
        new SeverRules.Victim(PLAIN, false, 40.0F, 0.0F, false, false, allowed);
    assertEquals(allowed, SeverRules.mayLosePart(DEFAULTS, living, true, true));
    assertEquals(allowed, SeverRules.severs(DEFAULTS, living, SWORD, true, true, 10.0F, 0.0));
    assertEquals(allowed, SeverRules.beheads(DEFAULTS, killed, SWORD, true, true, 10.0F, 0.0));
    assertEquals(allowed, SeverRules.takes(DEFAULTS, living, true, true, 1.0, 0.0));
  }

  @ParameterizedTest(name = "chance {0}, roll {1}: {2}")
  @CsvSource({"0.4, 0.39, true", "0.4, 0.4, false", "0.0, 0.0, false", "1.0, 0.999, true"})
  @DisplayName("a mod's own chance decides its cut, whatever the health and the chance to sever")
  void takesByTheGivenChance(final double chance, final double roll, final boolean takes) {
    final GoreSettings settings = DEFAULTS.with(GoreSetting.SEVER_CHANCE, 0);
    assertEquals(takes, SeverRules.takes(settings, hunter(40.0F, false), true, true, chance, roll));
  }

  @ParameterizedTest(name = "staggered {0}, roll {1}: {2}")
  @CsvSource({"false, 0.0, false", "true, 0.19, true", "true, 0.2, false"})
  @DisplayName("a mod's own cut takes a part from a lord only while staggered, and half as often")
  void takesFromALeader(final boolean staggered, final double roll, final boolean takes) {
    final SeverRules.Victim lord =
        new SeverRules.Victim(LEADER, false, 40.0F, 40.0F, staggered, false, true);
    assertEquals(takes, SeverRules.takes(DEFAULTS, lord, true, true, 0.4, roll));
  }

  @ParameterizedTest(name = "gore on {0}, cut recently {1}, pvp {2}: {3}")
  @CsvSource({
    "true, false, true, true",
    "false, false, true, false",
    "true, true, true, false",
    "true, false, false, false"
  })
  @DisplayName("a mod's own cut keeps to the switch, the cooldown and PvP")
  void takesKeepsTheRules(
      final boolean enabled, final boolean recent, final boolean pvp, final boolean takes) {
    final SeverRules.Victim player =
        new SeverRules.Victim(BodyRule.DEFAULT, true, 20.0F, 20.0F, false, recent, true);
    final GoreSettings settings = DEFAULTS.with(GoreSetting.ENABLED, enabled ? 1 : 0);
    assertEquals(takes, SeverRules.takes(settings, player, true, pvp, 1.0, 0.0));
  }
}
