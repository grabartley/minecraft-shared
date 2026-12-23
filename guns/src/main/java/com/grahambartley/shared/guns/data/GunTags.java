package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public final class GunTags {

  static final String COMMON = "c";

  public static final TagKey<Item> AMMUNITION = common("ammunition");
  public static final TagKey<Item> SILVER_AMMUNITION = common("ammunition/silver");
  public static final TagKey<Item> AMMO_CARRIERS = common("ammo_carriers");
  public static final TagKey<Item> GUN_CLEANING_TOOLS = common("tools/gun_cleaning");
  public static final TagKey<Item> GUNS = common("tools/guns");
  public static final TagKey<Block> PENETRABLE =
      TagKey.of(RegistryKeys.BLOCK, Guns.id("penetrable"));

  private GunTags() {}

  public static TagKey<Block> impact(final ImpactKind kind) {
    return TagKey.of(RegistryKeys.BLOCK, Guns.id("impact/" + kind.asString()));
  }

  private static TagKey<Item> common(final String path) {
    return TagKey.of(RegistryKeys.ITEM, Identifier.of(COMMON, path));
  }
}
