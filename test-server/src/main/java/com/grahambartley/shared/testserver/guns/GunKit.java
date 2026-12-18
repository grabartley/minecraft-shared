package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.item.MagazineItem;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

final class GunKit {

  static final String ARENA = "grahambartley_test_server:gun_arena";
  static final String LANE = "grahambartley_test_server:gun_lane";

  private GunKit() {}

  static ItemStack gun(final Item item, final GunState state) {
    final ItemStack gun = new ItemStack(item);
    GunComponents.set(gun, state);
    return gun;
  }

  static ItemStack muzzleLoaded(final Item item, final int charge, final Item round) {
    return gun(item, GunState.EMPTY.withCharge(charge).withChamber(new ItemStack(round)));
  }

  static ItemStack magazine(final Item item, final int rounds) {
    final ItemStack magazine = new ItemStack(item);
    if (rounds > 0) {
      MagazineItem.fill(magazine, new ItemStack(GunFixtures.PISTOL_ROUND, rounds), rounds);
    }
    return magazine;
  }

  static ItemStack magazineFed(final Item item, final Item magazine, final int rounds) {
    return gun(
        item,
        GunState.EMPTY
            .withChamber(new ItemStack(GunFixtures.PISTOL_ROUND))
            .withMagazine(magazine(magazine, rounds)));
  }

  static ItemStack box(final ItemStack... held) {
    final ItemStack box = new ItemStack(GunFixtures.CARTRIDGE_BOX);
    box.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(List.of(held)));
    return box;
  }

  static int inBox(final ItemStack box, final Item item) {
    return box
        .getOrDefault(DataComponentTypes.BUNDLE_CONTENTS, BundleContentsComponent.DEFAULT)
        .stream()
        .filter(stack -> stack.isOf(item))
        .mapToInt(ItemStack::getCount)
        .sum();
  }

  static ItemStack carried(final ServerPlayerEntity player, final Item item) {
    for (int slot = 0; slot < player.getInventory().size(); slot++) {
      if (player.getInventory().getStack(slot).isOf(item)) {
        return player.getInventory().getStack(slot);
      }
    }
    return ItemStack.EMPTY;
  }

  static int bullets(final TestContext context) {
    return context
        .getWorld()
        .getEntitiesByClass(BulletEntity.class, context.getTestBox().expand(8.0), bullet -> true)
        .size();
  }

  static IronGolemEntity golem(final TestContext context, final BlockPos relative) {
    final IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, relative);
    golem.setAiDisabled(true);
    return golem;
  }

  static float fire(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final ItemStack gun,
      final LivingEntity target) {
    final float before = target.getHealth();
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Gunfire.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, target),
        Gunfire.Outcome.FIRED,
        "the outcome of a clean loaded shot");
    return before - target.getHealth();
  }

  static List<Long> shotTicks(
      final TestContext context,
      final ServerPlayerEntity player,
      final long from,
      final long until,
      final boolean pressEachTick) {
    final List<Long> shots = new ArrayList<>();
    final int[] seen = {-1};
    TestPlayers.beforeEachTick(
        player,
        () -> {
          final long tick = context.getTick();
          if (tick < from || tick >= until) {
            return;
          }
          final int damage = player.getMainHandStack().getDamage();
          if (seen[0] >= 0 && damage > seen[0]) {
            shots.add(tick);
          }
          seen[0] = damage;
          if (pressEachTick) {
            press(player, Hand.MAIN_HAND);
          }
        });
    return shots;
  }

  static void press(final ServerPlayerEntity player, final Hand hand) {
    player.stopUsingItem();
    player.interactionManager.interactItem(
        player, player.getServerWorld(), player.getStackInHand(hand), hand);
  }

  static void well(final TestContext context, final BlockPos feet) {
    for (final BlockPos level : List.of(feet, feet.up())) {
      for (final Direction side : Direction.Type.HORIZONTAL) {
        context.setBlockState(level.offset(side), Blocks.GLASS);
      }
      context.setBlockState(level, Blocks.WATER);
    }
  }

  static GunOverrides override(
      final GunOverrides base, final Item gun, final GunStat stat, final double value) {
    return base.with(Registries.ITEM.getId(gun), stat, value);
  }
}
