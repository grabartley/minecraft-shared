package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.body.Bodies;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;

public final class HandLimits {

  public static final TagKey<Item> TWO_HANDED = TagKey.of(RegistryKeys.ITEM, Gore.id("two_handed"));

  private HandLimits() {}

  public static void register() {
    UseItemCallback.EVENT.register(
        (player, world, hand) -> {
          final ItemStack stack = player.getStackInHand(hand);
          return mayUse(player, stack)
              ? TypedActionResult.pass(stack)
              : TypedActionResult.fail(stack);
        });
    AttackEntityCallback.EVENT.register(
        (player, world, hand, entity, hit) ->
            armless(player) ? ActionResult.FAIL : ActionResult.PASS);
    AttackBlockCallback.EVENT.register(
        (player, world, hand, pos, direction) ->
            armless(player) ? ActionResult.FAIL : ActionResult.PASS);
  }

  public static boolean mayUse(final LivingEntity entity, final ItemStack stack) {
    return HandRules.mayUse(Bodies.state(entity), twoHanded(stack), stack.getUseAction());
  }

  public static boolean wields(final LivingEntity entity, final ItemStack stack) {
    return HandRules.wields(Bodies.state(entity), twoHanded(stack));
  }

  public static boolean wields(final LivingEntity entity, final Item item) {
    return HandRules.wields(Bodies.state(entity), item.getRegistryEntry().isIn(TWO_HANDED));
  }

  public static boolean aims(final LivingEntity entity, final boolean holding, final Item weapon) {
    return HandRules.aims(
        holding, Bodies.state(entity), weapon.getRegistryEntry().isIn(TWO_HANDED));
  }

  public static boolean armless(final LivingEntity entity) {
    return !HandRules.anyArm(Bodies.state(entity));
  }

  public static boolean bothArms(final LivingEntity entity) {
    return HandRules.bothArms(Bodies.state(entity));
  }

  private static boolean twoHanded(final ItemStack stack) {
    return stack.isIn(TWO_HANDED);
  }
}
