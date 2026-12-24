package com.grahambartley.shared.guns.api;

import com.google.gson.JsonElement;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.ModSpec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.world.World;

public final class GunModInfo {

  private final ModSpec spec;

  private GunModInfo(final ModSpec spec) {
    this.spec = spec;
  }

  public static Optional<GunModInfo> of(final World world, final ItemStack mod) {
    return GunDefinitions.of(world).modFor(mod).map(GunModInfo::new);
  }

  public static DataResult<GunModInfo> parse(final JsonElement file) {
    return ModSpec.CODEC.parse(JsonOps.INSTANCE, file).map(GunModInfo::new);
  }

  public String slot() {
    return spec.slot();
  }

  public boolean describes(final ItemStack mod) {
    return spec.items().matches(mod);
  }

  public Optional<Item> wornInto() {
    return spec.worn().flatMap(Registries.ITEM::getOrEmpty);
  }

  ModSpec spec() {
    return spec;
  }
}
