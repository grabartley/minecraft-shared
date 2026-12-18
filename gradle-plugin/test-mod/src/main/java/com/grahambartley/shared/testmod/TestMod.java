package com.grahambartley.shared.testmod;

import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class TestMod implements ModInitializer {

  public static final String MOD_ID = "shared_test_mod";
  public static final Identifier MARKER_ID = id("marker");

  public static Identifier id(String path) {
    return Identifier.of(MOD_ID, path);
  }

  @Override
  public void onInitialize() {
    Registry.register(Registries.ITEM, MARKER_ID, new Item(new Item.Settings()));
  }
}
