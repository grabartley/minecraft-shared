package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public final class Charging {

  private Charging() {}

  public static boolean takes(
      final Optional<GunSpec> spec, final GunState state, final ItemStack powder) {
    return spec.isPresent()
        && state.charge() <= 0
        && spec.get().charge().map(match -> match.matches(powder)).orElse(false);
  }

  public static boolean fill(
      final PlayerEntity player, final ItemStack gun, final ItemStack powder) {
    if (!(gun.getItem() instanceof GunItem item)) {
      return false;
    }
    final Optional<GunSpec> spec = GunDefinitions.gun(player.getWorld(), item.gun());
    final GunState state = GunComponents.state(gun);
    if (!takes(spec, state, powder)) {
      return false;
    }
    if (!Reloader.mayReload(player, gun)) {
      GunNoise.byHand(player, spec.get().sounds().click());
      return true;
    }
    final int shots =
        ResolvedGun.of(player, gun, false)
            .map(resolved -> resolved.stats().integer(GunStat.CHARGE_SHOTS))
            .orElse(spec.get().stats().integer(GunStat.CHARGE_SHOTS));
    GunComponents.set(gun, state.withCharge(shots));
    powder.decrementUnlessCreative(1, player);
    GunNoise.byHand(player, spec.get().sounds().charge());
    return true;
  }

  public static TypedActionResult<ItemStack> use(
      final PlayerEntity player, final World world, final Hand hand) {
    final ItemStack held = player.getStackInHand(hand);
    final Hand gunHand = hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
    if (!(held.getItem() instanceof GunItem)
        && fill(player, player.getStackInHand(gunHand), held)) {
      return TypedActionResult.success(held, world.isClient());
    }
    return TypedActionResult.pass(held);
  }
}
