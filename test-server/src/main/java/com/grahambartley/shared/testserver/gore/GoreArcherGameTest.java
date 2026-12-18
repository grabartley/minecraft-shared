package com.grahambartley.shared.testserver.gore;

import com.grahambartley.shared.testserver.mixin.MobGoalsAccessor;
import com.grahambartley.shared.testserver.mixin.PiglinBrainInvoker;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.LivingTargetCache;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.CrossbowAttackTask;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.ai.goal.CrossbowAttackGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.IllusionerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class GoreArcherGameTest implements FabricGameTest {

  static final int CUT = 1;
  static final BlockPos WHOLE = new BlockPos(2, 2, 4);
  static final BlockPos MAIMED = new BlockPos(6, 2, 4);
  static final BlockPos TARGET = new BlockPos(4, 2, 7);
  static final BlockPos BESIDE_WHOLE = new BlockPos(2, 2, 5);
  static final BlockPos BESIDE_MAIMED = new BlockPos(6, 2, 5);
  static final float FULL_PULL = 1.0F;

  static final class CrossbowProbe extends CrossbowAttackTask<PiglinEntity, LivingEntity> {

    boolean runs(final TestContext context, final PiglinEntity piglin) {
      return shouldRun(context.getWorld(), piglin);
    }
  }

  private static <T extends MobEntity> T archer(
      final TestContext context, final EntityType<T> type, final BlockPos at, final Item weapon) {
    final T archer = GoreKit.mob(context, type, at);
    archer.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
    archer.equipStack(EquipmentSlot.MAINHAND, new ItemStack(weapon));
    return archer;
  }

  private static HuskEntity target(final TestContext context, final BlockPos at) {
    return GoreKit.mob(context, EntityType.HUSK, at);
  }

  private static ItemStack loaded() {
    final ItemStack crossbow = new ItemStack(Items.CROSSBOW);
    crossbow.set(
        DataComponentTypes.CHARGED_PROJECTILES,
        ChargedProjectilesComponent.of(new ItemStack(Items.ARROW)));
    return crossbow;
  }

  private static List<PersistentProjectileEntity> shotBy(
      final TestContext context, final LivingEntity archer) {
    return context
        .getWorld()
        .getEntitiesByClass(
            PersistentProjectileEntity.class,
            context.getTestBox().expand(16.0),
            shot -> shot.getOwner() == archer);
  }

  private static boolean has(final MobEntity mob, final Class<? extends Goal> kind) {
    return ((MobGoalsAccessor) mob)
        .grahambartleyTestServer$goals().getGoals().stream()
            .map(PrioritizedGoal::getGoal)
            .anyMatch(kind::isInstance);
  }

  private static void expectBow(
      final TestContext context, final AbstractSkeletonEntity skeleton, final String when) {
    context.assertTrue(has(skeleton, BowAttackGoal.class), "it shoots " + when);
    context.assertFalse(has(skeleton, MeleeAttackGoal.class), "it does not close in " + when);
  }

  private static void expectFists(
      final TestContext context, final AbstractSkeletonEntity skeleton, final String when) {
    context.assertFalse(has(skeleton, BowAttackGoal.class), "it cannot shoot " + when);
    context.assertTrue(has(skeleton, MeleeAttackGoal.class), "it closes in " + when);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aOneArmedSkeletonFightsWithItsFistsUntilTheArmIsBack",
      tickLimit = 10)
  public void aOneArmedSkeletonFightsWithItsFistsUntilTheArmIsBack(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final AbstractSkeletonEntity skeleton = archer(context, EntityType.SKELETON, MAIMED, Items.BOW);
    expectBow(context, skeleton, "with both arms");
    context.runAtTick(CUT, () -> GoreKit.cut(context, skeleton, "left_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          context.assertTrue(skeleton.getMainHandStack().isOf(Items.BOW), "it keeps the bow");
          expectFists(context, skeleton, "with one arm");
          GoreKit.run(context, "gore body restore " + skeleton.getUuidAsString());
        });
    context.runAtTick(
        CUT + 2,
        () -> {
          expectBow(context, skeleton, "once the arm is back");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aLeglessStrayFightsWithItsFists",
      tickLimit = 10)
  public void aLeglessStrayFightsWithItsFists(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final AbstractSkeletonEntity stray = archer(context, EntityType.STRAY, MAIMED, Items.BOW);
    context.runAtTick(
        CUT,
        () -> {
          GoreKit.cut(context, stray, "left_leg");
          GoreKit.cut(context, stray, "right_leg");
        });
    context.runAtTick(
        CUT + 1,
        () -> {
          expectFists(context, stray, "with no legs");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aOneArmedSkeletonCannotDrawOrLooseItsBow",
      tickLimit = 10)
  public void aOneArmedSkeletonCannotDrawOrLooseItsBow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final AbstractSkeletonEntity whole = archer(context, EntityType.SKELETON, WHOLE, Items.BOW);
    final AbstractSkeletonEntity maimed = archer(context, EntityType.SKELETON, MAIMED, Items.BOW);
    final HuskEntity target = target(context, TARGET);
    context.runAtTick(CUT, () -> GoreKit.cut(context, maimed, "left_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          whole.setTarget(target);
          maimed.setTarget(target);
          final BowAttackGoal<AbstractSkeletonEntity> wholeDraw =
              new BowAttackGoal<>(whole, 1.0, 20, 15.0F);
          final BowAttackGoal<AbstractSkeletonEntity> maimedDraw =
              new BowAttackGoal<>(maimed, 1.0, 20, 15.0F);
          context.assertTrue(wholeDraw.canStart(), "a whole skeleton draws");
          context.assertFalse(maimedDraw.canStart(), "a one-armed skeleton cannot draw");
          final RangedWeaponItem bow = (RangedWeaponItem) Items.BOW;
          context.assertTrue(whole.canUseRangedWeapon(bow), "a whole skeleton aims a bow");
          context.assertFalse(maimed.canUseRangedWeapon(bow), "a one-armed one cannot aim it");
          whole.shootAt(target, FULL_PULL);
          maimed.shootAt(target, FULL_PULL);
          context.assertEquals(shotBy(context, whole).size(), 1, "a whole skeleton looses");
          context.assertTrue(shotBy(context, maimed).isEmpty(), "a one-armed one looses nothing");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aOneArmedPillagerCannotLoadOrFireItsCrossbow",
      tickLimit = 10)
  public void aOneArmedPillagerCannotLoadOrFireItsCrossbow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final PillagerEntity whole = archer(context, EntityType.PILLAGER, WHOLE, Items.CROSSBOW);
    final PillagerEntity maimed = archer(context, EntityType.PILLAGER, MAIMED, Items.CROSSBOW);
    final HuskEntity target = target(context, TARGET);
    context.runAtTick(CUT, () -> GoreKit.cut(context, maimed, "left_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          whole.setTarget(target);
          maimed.setTarget(target);
          context.assertTrue(
              new CrossbowAttackGoal<>(whole, 1.0, 8.0F).canStart(), "a whole pillager loads");
          context.assertFalse(
              new CrossbowAttackGoal<>(maimed, 1.0, 8.0F).canStart(),
              "a one-armed pillager cannot load");
          final RangedWeaponItem crossbow = (RangedWeaponItem) Items.CROSSBOW;
          context.assertTrue(whole.canUseRangedWeapon(crossbow), "a whole pillager aims");
          context.assertFalse(maimed.canUseRangedWeapon(crossbow), "a one-armed one cannot aim");
          whole.equipStack(EquipmentSlot.MAINHAND, loaded());
          maimed.equipStack(EquipmentSlot.MAINHAND, loaded());
          whole.shootAt(target, FULL_PULL);
          maimed.shootAt(target, FULL_PULL);
          context.assertEquals(shotBy(context, whole).size(), 1, "a whole pillager fires");
          context.assertTrue(shotBy(context, maimed).isEmpty(), "a one-armed one fires nothing");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aOneArmedPiglinCannotLoadOrFireItsCrossbow",
      tickLimit = 10)
  public void aOneArmedPiglinCannotLoadOrFireItsCrossbow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final PiglinEntity whole = archer(context, EntityType.PIGLIN, WHOLE, Items.CROSSBOW);
    final PiglinEntity maimed = archer(context, EntityType.PIGLIN, MAIMED, Items.CROSSBOW);
    final HuskEntity wholeTarget = target(context, BESIDE_WHOLE);
    final HuskEntity maimedTarget = target(context, BESIDE_MAIMED);
    context.runAtTick(CUT, () -> GoreKit.cut(context, maimed, "left_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          whole.getBrain().remember(MemoryModuleType.ATTACK_TARGET, wholeTarget);
          whole
              .getBrain()
              .remember(
                  MemoryModuleType.VISIBLE_MOBS,
                  new LivingTargetCache(whole, List.of(wholeTarget)));
          maimed.getBrain().remember(MemoryModuleType.ATTACK_TARGET, maimedTarget);
          maimed
              .getBrain()
              .remember(
                  MemoryModuleType.VISIBLE_MOBS,
                  new LivingTargetCache(maimed, List.of(maimedTarget)));
          final CrossbowProbe task = new CrossbowProbe();
          context.assertTrue(task.runs(context, whole), "a whole piglin loads");
          context.assertFalse(task.runs(context, maimed), "a one-armed piglin cannot load");
          context.assertTrue(
              PiglinBrainInvoker.grahambartleyTestServer$isHoldingCrossbow(whole),
              "a whole piglin keeps back to shoot");
          context.assertFalse(
              PiglinBrainInvoker.grahambartleyTestServer$isHoldingCrossbow(maimed),
              "a one-armed piglin does not keep back");
          final RangedWeaponItem crossbow = (RangedWeaponItem) Items.CROSSBOW;
          context.assertTrue(whole.canUseRangedWeapon(crossbow), "a whole piglin aims");
          context.assertFalse(maimed.canUseRangedWeapon(crossbow), "a one-armed one cannot aim");
          whole.equipStack(EquipmentSlot.MAINHAND, loaded());
          maimed.equipStack(EquipmentSlot.MAINHAND, loaded());
          whole.shootAt(wholeTarget, FULL_PULL);
          maimed.shootAt(maimedTarget, FULL_PULL);
          context.assertEquals(shotBy(context, whole).size(), 1, "a whole piglin fires");
          context.assertTrue(shotBy(context, maimed).isEmpty(), "a one-armed one fires nothing");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreArcherGameTest.aOneArmedIllusionerCannotLooseItsBow",
      tickLimit = 10)
  public void aOneArmedIllusionerCannotLooseItsBow(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final IllusionerEntity whole = archer(context, EntityType.ILLUSIONER, WHOLE, Items.BOW);
    final IllusionerEntity maimed = archer(context, EntityType.ILLUSIONER, MAIMED, Items.BOW);
    final HuskEntity target = target(context, TARGET);
    context.runAtTick(CUT, () -> GoreKit.cut(context, maimed, "left_arm"));
    context.runAtTick(
        CUT + 1,
        () -> {
          whole.setTarget(target);
          maimed.setTarget(target);
          context.assertTrue(
              new BowAttackGoal<>(whole, 0.5, 20, 15.0F).canStart(), "a whole illusioner draws");
          context.assertFalse(
              new BowAttackGoal<>(maimed, 0.5, 20, 15.0F).canStart(),
              "a one-armed illusioner cannot draw");
          whole.shootAt(target, FULL_PULL);
          maimed.shootAt(target, FULL_PULL);
          context.assertEquals(shotBy(context, whole).size(), 1, "a whole illusioner looses");
          context.assertTrue(shotBy(context, maimed).isEmpty(), "a one-armed one looses nothing");
          GoreKit.finish(context);
        });
  }
}
