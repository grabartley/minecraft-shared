package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.Gore;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;

public final class GoreDamage {

  public static final RegistryKey<DamageType> BLEEDING =
      RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Gore.id("bleeding"));
  public static final RegistryKey<DamageType> SEARING =
      RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Gore.id("searing"));

  private GoreDamage() {}

  public static DamageSource bleeding(final World world) {
    return source(world, BLEEDING);
  }

  public static DamageSource searing(final World world) {
    return source(world, SEARING);
  }

  private static DamageSource source(final World world, final RegistryKey<DamageType> type) {
    return new DamageSource(world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(type));
  }
}
