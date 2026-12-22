package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.WaterRule;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public final class Carried {

  private Carried() {}

  public static void tick(final LivingEntity holder, final ItemStack stack) {
    final World world = holder.getWorld();
    if (!world.isClient()) {
      GunComponents.migrate(stack);
      if (holder.isSubmergedInWater() && stack.getItem() instanceof GunItem item) {
        GunDefinitions.gun(world, item.gun()).ifPresent(spec -> soak(stack, spec));
      }
    }
    for (final Hand hand : Hand.values()) {
      if (holder.getStackInHand(hand) == stack) {
        ResolvedGun.of(holder, hand, stack)
            .ifPresent(resolved -> Unsteadiness.watch(holder, resolved.stats()));
      }
    }
  }

  public static void tickHands(final LivingEntity holder) {
    for (final Hand hand : Hand.values()) {
      final ItemStack stack = holder.getStackInHand(hand);
      if (stack.getItem() instanceof GunItem) {
        tick(holder, stack);
      }
    }
  }

  static void soak(final ItemStack stack, final GunSpec spec) {
    final GunState state = GunComponents.state(stack);
    if (spec.water() == WaterRule.LOSE_ROUND && state.chambered()) {
      GunComponents.set(stack, state.withChamber(ItemStack.EMPTY).withProgress(0));
    } else if (spec.water() == WaterRule.JAM && !state.soaked()) {
      GunComponents.set(stack, state.withSoaked(true));
    }
  }
}
