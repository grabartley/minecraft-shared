package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.Gore;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;

public final class BodyZoneData {

  public static final RegistryKey<Registry<BodyZones>> ZONES =
      RegistryKey.ofRegistry(Gore.id("body_zones"));

  public static final Identifier HUMANOID = Gore.id("humanoid");

  private BodyZoneData() {}

  public static void register() {
    DynamicRegistries.registerSynced(ZONES, BodyZones.CODEC);
  }

  public static BodyZones zones(final DynamicRegistryManager registries) {
    return registries
        .getOptional(ZONES)
        .map(registry -> registry.get(HUMANOID))
        .orElse(BodyZones.DEFAULT);
  }
}
