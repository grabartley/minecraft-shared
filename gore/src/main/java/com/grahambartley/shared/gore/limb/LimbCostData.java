package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.Gore;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;

public final class LimbCostData {

  public static final RegistryKey<Registry<LimbCosts>> COSTS =
      RegistryKey.ofRegistry(Gore.id("limb_costs"));

  public static final Identifier HUMANOID = Gore.id("humanoid");

  private LimbCostData() {}

  public static void register() {
    DynamicRegistries.registerSynced(COSTS, LimbCosts.CODEC);
  }

  public static LimbCosts costs(final DynamicRegistryManager registries) {
    return registries
        .getOptional(COSTS)
        .map(registry -> registry.get(HUMANOID))
        .orElse(LimbCosts.DEFAULT);
  }
}
