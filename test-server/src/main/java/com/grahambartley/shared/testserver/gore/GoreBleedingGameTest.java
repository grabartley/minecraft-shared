package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gore.bleed.GoreDamage;
import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.settings.GoreSetting;
import com.grahambartley.shared.testserver.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public final class GoreBleedingGameTest implements FabricGameTest {

  static final int CUT = 1;
  static final int PULSE = 60;
  static final int HALF_PULSE = PULSE / 2;
  static final float FULL = 20.0F;
  static final float HALF_HEART = 1.0F;
  static final float ONE_HEART = 2.0F;
  static final int SHORT_BLEED_SECONDS = 4;
  static final int SECOND_CUT = CUT + 40;
  static final int NO_REGEN_FOOD = 17;

  private static void expectHealth(
      final TestContext context,
      final LivingEntity body,
      final int tick,
      final float health,
      final String why) {
    context.runAtTick(
        tick, () -> context.assertEquals(body.getHealth(), health, why + " at tick " + tick));
  }

  private static ServerPlayerEntity bleeder(final TestContext context, final Item held) {
    final ServerPlayerEntity player = TestPlayers.join(context, GoreKit.VICTIM);
    player.getHungerManager().setFoodLevel(NO_REGEN_FOOD);
    player.getHungerManager().setSaturationLevel(0.0F);
    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(held));
    return player;
  }

  private static void sear(
      final TestContext context, final ServerPlayerEntity player, final float health) {
    context.runAtTick(START - 1, () -> GoreKit.cut(context, player, "left_leg"));
    context.runAtTick(
        START,
        () -> {
          player.setHealth(health);
          context.assertTrue(Wounds.bleeding(player), "the player bleeds before the sear");
          final ActionResult used =
              player.interactionManager.interactItem(
                  player, context.getWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
          context.assertTrue(used.isAccepted(), "the sear is used in the air");
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.aBleedingBodyLosesHalfAHeartEveryPulse",
      tickLimit = CUT + 3 * PULSE)
  public void aBleedingBodyLosesHalfAHeartEveryPulse(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, FULL);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    expectHealth(context, husk, CUT + HALF_PULSE, FULL, "no pulse before three seconds");
    context.runAtTick(
        CUT + PULSE + HALF_PULSE,
        () -> {
          context.assertEquals(husk.getHealth(), FULL - HALF_HEART, "one pulse took half a heart");
          context.assertTrue(
              husk.getRecentDamageSource().isOf(GoreDamage.BLEEDING), "the pulse is bleeding");
        });
    context.runAtTick(
        CUT + 2 * PULSE + HALF_PULSE,
        () -> {
          context.assertEquals(husk.getHealth(), FULL - 2 * HALF_HEART, "two pulses took a heart");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.bleedingNeverTakesTheLastHeart",
      tickLimit = CUT + 3 * PULSE)
  public void bleedingNeverTakesTheLastHeart(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, ONE_HEART + HALF_HEART / 2);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    expectHealth(context, husk, CUT + PULSE + HALF_PULSE, ONE_HEART, "a pulse stops at one heart");
    context.runAtTick(
        CUT + 2 * PULSE + HALF_PULSE,
        () -> {
          context.assertEquals(husk.getHealth(), ONE_HEART, "a later pulse takes nothing");
          context.assertTrue(Wounds.bleeding(husk), "the wound is still open");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.aWoundClosesOnItsOwnAfterTheBleedTime",
      tickLimit = CUT + 3 * PULSE)
  public void aWoundClosesOnItsOwnAfterTheBleedTime(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN.with(GoreSetting.BLEED_SECONDS, SHORT_BLEED_SECONDS));
    final HuskEntity husk = GoreKit.husk(context, FULL);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(
        CUT + PULSE + HALF_PULSE / 3,
        () -> {
          context.assertTrue(Wounds.bleeding(husk), "the wound is open before four seconds");
          context.assertEquals(husk.getHealth(), FULL - HALF_HEART, "the open wound pulsed");
        });
    context.runAtTick(
        CUT + 2 * PULSE + HALF_PULSE,
        () -> {
          context.assertFalse(Wounds.bleeding(husk), "the wound closed after four seconds");
          context.assertEquals(
              husk.getHealth(), FULL - HALF_HEART, "a closed wound does not pulse");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.aSecondCutRestartsThePulse",
      tickLimit = SECOND_CUT + 3 * PULSE)
  public void aSecondCutRestartsThePulse(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, FULL);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(SECOND_CUT, () -> GoreKit.cut(context, husk, "left_arm"));
    expectHealth(
        context,
        husk,
        SECOND_CUT + PULSE - HALF_PULSE / 3,
        FULL,
        "no pulse three seconds after the first cut");
    context.runAtTick(
        SECOND_CUT + PULSE + HALF_PULSE,
        () -> {
          context.assertEquals(
              husk.getHealth(),
              FULL - HALF_HEART,
              "the pulse comes three seconds after the second");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.aTorchSearsTheWoundShutThroughArmourAndFireResistance",
      tickLimit = START + 5)
  public void aTorchSearsTheWoundShutThroughArmourAndFireResistance(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = bleeder(context, Items.TORCH);
    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
    player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 1200));
    sear(context, player, FULL);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertFalse(Wounds.bleeding(player), "the sear closed the wound");
          context.assertEquals(player.getHealth(), FULL - ONE_HEART, "the sear cost a heart");
          context.assertTrue(
              player.getRecentDamageSource().isOf(GoreDamage.SEARING), "the hurt is searing");
          context.assertEquals(player.getMainHandStack().getCount(), 1, "the torch stays");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.flintAndSteelSearsTheWoundShutAndWears",
      tickLimit = START + 5)
  public void flintAndSteelSearsTheWoundShutAndWears(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = bleeder(context, Items.FLINT_AND_STEEL);
    sear(context, player, FULL);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertFalse(Wounds.bleeding(player), "the sear closed the wound");
          context.assertEquals(player.getHealth(), FULL - ONE_HEART, "the sear cost a heart");
          context.assertEquals(player.getMainHandStack().getDamage(), 1, "the flint wore once");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreBleedingGameTest.aSearNeverTakesTheLastHalfHeart",
      tickLimit = START + 5)
  public void aSearNeverTakesTheLastHalfHeart(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = bleeder(context, Items.SOUL_TORCH);
    sear(context, player, ONE_HEART);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertFalse(Wounds.bleeding(player), "the sear closed the wound");
          context.assertTrue(player.isAlive(), "the sear did not kill");
          context.assertEquals(player.getHealth(), HALF_HEART, "the sear left half a heart");
          GoreKit.finish(context, player);
        });
  }
}
