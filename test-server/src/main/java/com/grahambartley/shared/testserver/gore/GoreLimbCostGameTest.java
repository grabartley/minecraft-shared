package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.testserver.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GoreLimbCostGameTest implements FabricGameTest {

  static final int CUT = 1;
  static final double ONE_LEG_PACE = 0.6;
  static final double ATTACK_PACE = 0.75;
  static final double PLAYER_ATTACK_SPEED = 4.0;
  static final int MELEE_TICKS = 20;
  static final float CERTAIN_DROP = 2.0F;
  static final int HUNGRY = 17;
  static final BlockPos TARGET = new BlockPos(4, 2, 6);

  static final class MeleeProbe extends MeleeAttackGoal {

    MeleeProbe(final PathAwareEntity mob) {
      super(mob, 1.0, false);
    }

    int cooldownAfterABlow() {
      resetCooldown();
      return getCooldown();
    }
  }

  private static List<ItemEntity> dropped(final TestContext context, final Item item) {
    return context
        .getWorld()
        .getEntitiesByClass(
            ItemEntity.class, context.getTestBox(), entity -> entity.getStack().isOf(item));
  }

  private static HuskEntity armed(final TestContext context, final float dropChance) {
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    husk.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
    husk.setEquipmentDropChance(EquipmentSlot.MAINHAND, dropChance);
    husk.setEquipmentDropChance(EquipmentSlot.OFFHAND, dropChance);
    return husk;
  }

  private static void armless(final TestContext context, final LivingEntity body) {
    GoreKit.cut(context, body, "right_arm");
    GoreKit.cut(context, body, "left_arm");
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aLostLegSlowsByFortyPercentUntilItIsBack",
      tickLimit = 10)
  public void aLostLegSlowsByFortyPercentUntilItIsBack(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final double walk = husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
    final double jump = husk.getAttributeValue(EntityAttributes.GENERIC_JUMP_STRENGTH);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "left_leg"));
    context.runAtTick(
        CUT + 1,
        () -> {
          GoreKit.expectPace(
              context,
              husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              walk,
              ONE_LEG_PACE,
              "one leg walks 40% slower");
          context.assertTrue(
              husk.getAttributeValue(EntityAttributes.GENERIC_JUMP_STRENGTH) < jump,
              "one leg jumps lower");
          husk.setSprinting(true);
          context.assertFalse(husk.isSprinting(), "one leg cannot sprint");
          GoreKit.run(context, "gore body restore " + husk.getUuidAsString());
        });
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertEquals(
              husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              walk,
              "the walk is back with the leg");
          context.assertEquals(
              husk.getAttributeValue(EntityAttributes.GENERIC_JUMP_STRENGTH),
              jump,
              "the jump is back with the leg");
          husk.setSprinting(true);
          context.assertTrue(husk.isSprinting(), "the sprint is back with the leg");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aLostArmDropsWhatItHeldOnceAndHoldsNothing",
      tickLimit = 10)
  public void aLostArmDropsWhatItHeldOnceAndHoldsNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = armed(context, CERTAIN_DROP);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          context.assertTrue(husk.getMainHandStack().isEmpty(), "the lost hand is empty");
          context.assertEquals(dropped(context, Items.IRON_SWORD).size(), 1, "the sword fell");
          husk.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TORCH));
        });
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertTrue(husk.getOffHandStack().isEmpty(), "the lost arm's hand stays empty");
          context.assertEquals(
              dropped(context, Items.IRON_SWORD).size(), 1, "the sword fell only once");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aMobDropsOnlyWhatItCouldDropOnDeath",
      tickLimit = 10)
  public void aMobDropsOnlyWhatItCouldDropOnDeath(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = armed(context, 0.0F);
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          context.assertTrue(husk.getMainHandStack().isEmpty(), "the lost hand is empty");
          context.assertTrue(
              dropped(context, Items.IRON_SWORD).isEmpty(), "a kit it keeps on death never falls");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aPlayersOtherArmBecomesTheFightingArm",
      tickLimit = START + 5)
  public void aPlayersOtherArmBecomesTheFightingArm(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = GoreKit.fighter(context, Items.IRON_SWORD);
    player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
    context.runAtTick(START, () -> GoreKit.cut(context, player, "right_arm"));
    context.runAtTick(
        START + 2,
        () -> {
          context.assertEquals(player.getMainArm(), Arm.LEFT, "the left arm fights");
          context.assertTrue(
              player.getMainHandStack().isOf(Items.BREAD), "the left hand keeps what it held");
          context.assertTrue(player.getOffHandStack().isEmpty(), "the lost hand holds nothing");
          context.assertEquals(
              dropped(context, Items.IRON_SWORD).size(), 1, "the sword fell with the arm");
          GoreKit.expectPace(
              context,
              player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_SPEED),
              PLAYER_ATTACK_SPEED,
              ATTACK_PACE,
              "blows come 25% slower");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aMobStrikesSlowerWithItsOtherArm",
      tickLimit = 10)
  public void aMobStrikesSlowerWithItsOtherArm(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final MeleeProbe melee = new MeleeProbe(husk);
    context.assertEquals(melee.cooldownAfterABlow(), MELEE_TICKS, "a whole mob's blow pace");
    context.runAtTick(CUT, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          context.assertEquals(
              melee.cooldownAfterABlow(),
              (int) Math.round(MELEE_TICKS / ATTACK_PACE),
              "blows come 25% slower");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aOneArmedPlayerCannotDrawABow",
      tickLimit = START + 5)
  public void aOneArmedPlayerCannotDrawABow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity whole = GoreKit.fighter(context, Items.BOW);
    final ServerPlayerEntity maimed = TestPlayers.join(context, GoreKit.VICTIM);
    maimed.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.BOW));
    whole.getInventory().insertStack(new ItemStack(Items.ARROW, 8));
    maimed.getInventory().insertStack(new ItemStack(Items.ARROW, 8));
    context.runAtTick(START - 1, () -> GoreKit.cut(context, maimed, "left_arm"));
    context.runAtTick(
        START,
        () -> {
          whole.interactionManager.interactItem(
              whole, context.getWorld(), whole.getMainHandStack(), Hand.MAIN_HAND);
          maimed.interactionManager.interactItem(
              maimed, context.getWorld(), maimed.getMainHandStack(), Hand.MAIN_HAND);
          context.assertTrue(whole.isUsingItem(), "a whole player draws the bow");
          context.assertFalse(maimed.isUsingItem(), "a one-armed player cannot draw it");
          GoreKit.finish(context, whole, maimed);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.anArmlessPlayerCannotStrikeButCanEat",
      tickLimit = START + 5)
  public void anArmlessPlayerCannotStrikeButCanEat(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ServerPlayerEntity player = GoreKit.fighter(context, Items.BREAD);
    player.getHungerManager().setFoodLevel(HUNGRY);
    context.runAtTick(START - 1, () -> armless(context, player));
    context.runAtTick(
        START,
        () -> {
          player.networkHandler.onPlayerInteractEntity(
              PlayerInteractEntityC2SPacket.attack(husk, false));
          player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.BREAD));
          player.interactionManager.interactItem(
              player, context.getWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
          context.assertEquals(husk.getHealth(), husk.getMaxHealth(), "no blow lands");
          context.assertTrue(player.isUsingItem(), "an armless player still eats");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.aWholePlayerStrikesThroughTheSamePacket",
      tickLimit = START + 5)
  public void aWholePlayerStrikesThroughTheSamePacket(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ServerPlayerEntity player = GoreKit.fighter(context, Items.BREAD);
    context.runAtTick(
        START,
        () -> {
          player.networkHandler.onPlayerInteractEntity(
              PlayerInteractEntityC2SPacket.attack(husk, false));
          context.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the blow lands");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreLimbCostGameTest.anArmlessMobStrikesOnlyWhenItsDataLetsItBite",
      tickLimit = 10)
  public void anArmlessMobStrikesOnlyWhenItsDataLetsItBite(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ZombieVillagerEntity biter =
        GoreKit.mob(context, EntityType.ZOMBIE_VILLAGER, GoreKit.FIGHTER);
    final HuskEntity target = GoreKit.mob(context, EntityType.HUSK, TARGET);
    context.runAtTick(
        CUT,
        () -> {
          armless(context, husk);
          armless(context, biter);
        });
    context.runAtTick(
        CUT + 1,
        () -> {
          context.assertFalse(husk.tryAttack(target), "an armless husk cannot strike");
          context.assertEquals(target.getHealth(), target.getMaxHealth(), "nothing landed");
        });
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertTrue(biter.tryAttack(target), "a biter strikes with no arms");
          context.assertTrue(target.getHealth() < target.getMaxHealth(), "the bite landed");
          GoreKit.finish(context);
        });
  }
}
