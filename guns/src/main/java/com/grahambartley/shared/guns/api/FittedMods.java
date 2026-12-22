package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.item.GunMods;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class FittedMods {

  private FittedMods() {}

  public static Map<String, ItemStack> list(final ItemStack gun) {
    return GunMods.fitted(gun);
  }

  public static Optional<String> slotFor(
      final World world, final ItemStack gun, final ItemStack mod) {
    return GunMods.slotFor(gun, mod, GunDefinitions.of(world));
  }

  public static Optional<ItemStack> fit(
      final PlayerEntity player, final ItemStack gun, final ItemStack mod) {
    return GunMods.fit(player, gun, mod);
  }

  public static ItemStack takeOff(
      final PlayerEntity player, final ItemStack gun, final String slot) {
    return GunMods.remove(player, gun, slot);
  }
}
