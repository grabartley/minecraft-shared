package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Blows;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.settings.GoreSetting;
import com.grahambartley.shared.gore.sever.BlowReading;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GoreSeveringGameTest implements FabricGameTest {

  static final double LEG = 0.2;
  static final double RIGHT = 0.5;
  static final float BADLY_HURT_HEALTH = 10.0F;

  static final RegistryKey<DamageType> MARKED_BLOW =
      RegistryKey.of(RegistryKeys.DAMAGE_TYPE, GoreFixtures.id("marked_blow"));

  private static void swingAtTheRightLeg(
      final TestContext context, final ServerPlayerEntity fighter, final LivingEntity victim) {
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, victim, LEG, RIGHT);
          fighter.attack(victim);
        });
  }

  private static void expectWhole(
      final TestContext context,
      final LivingEntity victim,
      final String why,
      final ServerPlayerEntity... players) {
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(victim.getHealth() < victim.getMaxHealth(), "the blow landed");
          context.assertTrue(GoreKit.whole(victim), why);
          GoreKit.finish(context, players);
        });
  }

  private static void expectRightLegCut(
      final TestContext context, final LivingEntity victim, final ServerPlayerEntity... players) {
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(Bodies.missing(victim, BodyPart.RIGHT_LEG), "the right leg is cut");
          context.assertEquals(Bodies.state(victim).parts().size(), 1, "the parts the blow took");
          GoreKit.finish(context, players);
        });
  }

  private static DamageSource typed(
      final LivingEntity attacker, final RegistryKey<DamageType> type) {
    return new DamageSource(
        attacker.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(type), attacker);
  }

  private static ServerPlayerEntity victimPlayer(final TestContext context) {
    final ServerPlayerEntity victim = TestPlayers.join(context, GoreKit.VICTIM);
    GoreKit.face(victim, GoreKit.NORTH);
    context.runAtTick(START - 1, () -> victim.setHealth(BADLY_HURT_HEALTH));
    return victim;
  }

  private static void pvp(final TestContext context, final boolean enabled) {
    context.getWorld().getServer().setPvpEnabled(enabled);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aSwordBlowCutsTheLegTheFighterAimsAt",
      tickLimit = START + 5)
  public void aSwordBlowCutsTheLegTheFighterAimsAt(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, husk);
    expectRightLegCut(context, husk, fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aMobWithNoBodyRuleKeepsItsParts",
      tickLimit = START + 5)
  public void aMobWithNoBodyRuleKeepsItsParts(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final VillagerEntity villager = GoreKit.mob(context, EntityType.VILLAGER, GoreKit.VICTIM);
    GoreKit.face(villager, GoreKit.NORTH);
    villager.setHealth(BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, villager);
    expectWhole(context, villager, "a mob with no body rule keeps its parts", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.dismembermentTurnedOffCutsNothing",
      tickLimit = START + 5)
  public void dismembermentTurnedOffCutsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN.with(GoreSetting.ENABLED, 0));
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, husk);
    expectWhole(context, husk, "nothing is cut while dismemberment is off", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aRollAboveTheChanceToSeverCutsNothing",
      tickLimit = START + 5)
  public void aRollAboveTheChanceToSeverCutsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, husk);
    expectWhole(context, husk, "no roll is under a chance to sever of 0", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aPlayerIsMaimedByAPlayerWithPvpOn",
      tickLimit = START + 5)
  public void aPlayerIsMaimedByAPlayerWithPvpOn(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    pvp(context, true);
    final ServerPlayerEntity victim = victimPlayer(context);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, victim);
    expectRightLegCut(context, victim, fighter, victim);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.noPlayerIsMaimedWhilePlayersMaimedIsOff",
      tickLimit = START + 5)
  public void noPlayerIsMaimedWhilePlayersMaimedIsOff(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN.with(GoreSetting.PLAYERS_MAIMED, 0));
    pvp(context, true);
    final ServerPlayerEntity victim = victimPlayer(context);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, victim);
    expectWhole(context, victim, "a player keeps their parts", fighter, victim);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.noPlayerIsMaimedByAPlayerWithPvpOff",
      tickLimit = START + 5)
  public void noPlayerIsMaimedByAPlayerWithPvpOff(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    pvp(context, false);
    final ServerPlayerEntity victim = victimPlayer(context);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, victim);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(GoreKit.whole(victim), "a player keeps their parts with PvP off");
          GoreKit.finish(context, fighter, victim);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aStaggerOnlyBodyKeepsItsPartsWhenOnlyBadlyHurt",
      tickLimit = START + 5)
  public void aStaggerOnlyBodyKeepsItsPartsWhenOnlyBadlyHurt(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final VindicatorEntity vindicator = GoreKit.mob(context, EntityType.VINDICATOR, GoreKit.VICTIM);
    GoreKit.face(vindicator, GoreKit.NORTH);
    vindicator.setHealth(BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, vindicator);
    expectWhole(context, vindicator, "badly hurt alone does not open it", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aStaggerOnlyBodyIsCutWhileStaggered",
      tickLimit = START + 5)
  public void aStaggerOnlyBodyIsCutWhileStaggered(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final VindicatorEntity vindicator = GoreKit.mob(context, EntityType.VINDICATOR, GoreKit.VICTIM);
    GoreKit.face(vindicator, GoreKit.NORTH);
    vindicator.addCommandTag(GoreFixtures.STAGGERED);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, vindicator);
    expectRightLegCut(context, vindicator, fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aBodyWithNoChanceScaleIsNeverCut",
      tickLimit = START + 5)
  public void aBodyWithNoChanceScaleIsNeverCut(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final EvokerEntity evoker = GoreKit.mob(context, EntityType.EVOKER, GoreKit.VICTIM);
    GoreKit.face(evoker, GoreKit.NORTH);
    evoker.setHealth(BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, evoker);
    expectWhole(context, evoker, "a chance scale of 0 never cuts", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aBareFistNeverSeversEvenAMassiveBlow",
      tickLimit = START + 5)
  public void aBareFistNeverSeversEvenAMassiveBlow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 18.0F);
    final ServerPlayerEntity fighter = TestPlayers.join(context, GoreKit.FIGHTER);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), 12.0F);
        });
    expectWhole(context, husk, "a bare fist never severs", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.fireAndFallsNeverSever",
      tickLimit = START + 5)
  public void fireAndFallsNeverSever(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity burnt = GoreKit.husk(context, 18.0F);
    final HuskEntity fallen = GoreKit.mob(context, EntityType.HUSK, new BlockPos(6, 2, 4));
    GoreKit.face(fallen, GoreKit.NORTH);
    fallen.setHealth(18.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, burnt, LEG, RIGHT);
          GoreKit.hit(burnt, typed(fighter, DamageTypes.ON_FIRE), 12.0F);
          GoreKit.aim(fighter, fallen, LEG, RIGHT);
          GoreKit.hit(fallen, typed(fighter, DamageTypes.FALL), 12.0F);
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(burnt.getHealth() < 18.0F, "the fire hurt");
          context.assertTrue(fallen.getHealth() < 18.0F, "the fall hurt");
          context.assertTrue(GoreKit.whole(burnt), "fire never severs");
          context.assertTrue(GoreKit.whole(fallen), "a fall never severs");
          GoreKit.finish(context, fighter);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aBlowUnderTheStrongShareCutsNothing",
      tickLimit = START + 5)
  public void aBlowUnderTheStrongShareCutsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 5.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), 2.0F);
        });
    expectWhole(context, husk, "a blow under 15% of max health cuts nothing", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aVictimNeitherStaggeredNorBadlyHurtIsNotCut",
      tickLimit = START + 5)
  public void aVictimNeitherStaggeredNorBadlyHurtIsNotCut(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, husk);
    expectWhole(context, husk, "a victim left above 35% health is not open", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aMassiveBlowCutsWithoutAnEdge",
      tickLimit = START + 5)
  public void aMassiveBlowCutsWithoutAnEdge(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 16.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.STICK);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), 10.0F);
        });
    expectRightLegCut(context, husk, fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.anEdgelessBlowUnderTheMassiveShareCutsNothing",
      tickLimit = START + 5)
  public void anEdgelessBlowUnderTheMassiveShareCutsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 12.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.STICK);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), 9.0F);
        });
    expectWhole(context, husk, "a stick blow under 50% of max health cuts nothing", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aBlowTheShieldBlocksCutsNothing",
      tickLimit = START + 5)
  public void aBlowTheShieldBlocksCutsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    pvp(context, true);
    final ServerPlayerEntity victim = victimPlayer(context);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(
        START - 10,
        () -> {
          victim.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.SHIELD));
          victim.setCurrentHand(Hand.OFF_HAND);
        });
    context.runAtTick(
        START - 1, () -> context.assertTrue(victim.isBlocking(), "the victim is blocking"));
    swingAtTheRightLeg(context, fighter, victim);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(victim.getHealth(), BADLY_HURT_HEALTH, "the shield took the blow");
          context.assertTrue(GoreKit.whole(victim), "a blocked blow cuts nothing");
          GoreKit.finish(context, fighter, victim);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.anAttackMarkedAsSeveringCutsWithoutAnEdge",
      tickLimit = START + 5)
  public void anAttackMarkedAsSeveringCutsWithoutAnEdge(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.STICK);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT);
          GoreKit.hit(husk, typed(fighter, MARKED_BLOW), 4.0F);
        });
    expectRightLegCut(context, husk, fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.anAttackerThatCutsOnlyWithMarkedAttacksCutsNothingElse",
      tickLimit = 10)
  public void anAttackerThatCutsOnlyWithMarkedAttacksCutsNothingElse(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final ZombieEntity zombie = GoreKit.mob(context, EntityType.ZOMBIE, GoreKit.FIGHTER);
    zombie.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
    context.runAtTick(1, () -> GoreKit.hit(husk, GoreKit.blowFrom(zombie), 9.0F));
    context.runAtTick(
        2,
        () -> {
          context.assertTrue(husk.getHealth() < BADLY_HURT_HEALTH, "the blow landed");
          context.assertTrue(GoreKit.whole(husk), "its sword blow cuts nothing");
          final Blow marked = BlowReading.read(typed(zombie, MARKED_BLOW), husk);
          context.assertTrue(marked.severing() && !marked.barred(), "its marked attack severs");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.anAttackerThatCutsWithEveryBlowSeversBareHanded",
      tickLimit = 10)
  public void anAttackerThatCutsWithEveryBlowSeversBareHanded(final TestContext context) {
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    final PiglinBruteEntity brute = GoreKit.mob(context, EntityType.PIGLIN_BRUTE, GoreKit.FIGHTER);
    final ZombieEntity zombie = GoreKit.mob(context, EntityType.ZOMBIE, new BlockPos(2, 2, 2));
    final HuskEntity plain = GoreKit.mob(context, EntityType.HUSK, new BlockPos(6, 2, 2));
    context.runAtTick(
        1,
        () -> {
          final Blow claws = BlowReading.read(GoreKit.blowFrom(brute), husk);
          context.assertTrue(claws.severing() && !claws.barred(), "the brute's bare blow severs");
          final Blow unmarked = BlowReading.read(GoreKit.blowFrom(zombie), husk);
          context.assertTrue(unmarked.barred(), "a marked-only attacker's plain blow is barred");
          final Blow bare = BlowReading.read(GoreKit.blowFrom(plain), husk);
          context.assertFalse(bare.severing(), "a weapon-only attacker's bare blow is no cut");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aBodyAModProtectsKeepsItsParts",
      tickLimit = START + 5)
  public void aBodyAModProtectsKeepsItsParts(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, BADLY_HURT_HEALTH);
    husk.addCommandTag(GoreFixtures.PROTECTED);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swingAtTheRightLeg(context, fighter, husk);
    expectWhole(context, husk, "a body a mod protects keeps its parts", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreSeveringGameTest.aModCutsAPartByItsOwnChance",
      tickLimit = 10)
  public void aModCutsAPartByItsOwnChance(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final HuskEntity guarded = GoreKit.mob(context, EntityType.HUSK, new BlockPos(6, 2, 4));
    guarded.addCommandTag(GoreFixtures.PROTECTED);
    final ZombieEntity attacker = GoreKit.mob(context, EntityType.ZOMBIE, GoreKit.FIGHTER);
    context.runAtTick(
        1,
        () -> {
          final DamageSource blow = GoreKit.blowFrom(attacker);
          context.assertFalse(
              Blows.cut(husk, blow, BodyPart.LEFT_ARM, 0.0), "a chance of 0 cuts nothing");
          context.assertFalse(
              Blows.cut(guarded, blow, BodyPart.LEFT_ARM, 1.0), "a protected body is not cut");
          context.assertTrue(GoreKit.whole(husk) && GoreKit.whole(guarded), "both are whole");
          context.assertTrue(
              Blows.cut(husk, blow, BodyPart.LEFT_ARM, 1.0), "a chance of 1 cuts the arm");
          context.assertTrue(Bodies.missing(husk, BodyPart.LEFT_ARM), "the left arm is gone");
          context.assertFalse(
              Blows.cut(husk, blow, BodyPart.RIGHT_ARM, 1.0), "no second part comes off so soon");
          GoreKit.finish(context);
        });
  }
}
