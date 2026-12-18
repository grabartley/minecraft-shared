package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.item.MagazineItem;
import com.grahambartley.shared.guns.state.GunMigration;
import com.grahambartley.shared.guns.state.LegacyGunState;
import net.fabricmc.api.ModInitializer;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public final class GunFixtures implements ModInitializer {

  public static final String MOD_ID = "grahambartley_test_server";

  public static final ItemMatch PISTOL_ROUNDS =
      ItemMatch.tag(TagKey.of(RegistryKeys.ITEM, id("pistol_rounds")));

  public static final ComponentType<LegacyGunState> LEGACY_GUN =
      GunMigration.adoptComponent(id("legacy_gun"));

  public static final Item WHEELLOCK_PISTOL = gun("wheellock_pistol", 200);
  public static final Item MUSKETOON = gun("musketoon", 160);
  public static final Item SERVICE_PISTOL = gun("service_pistol", 600);
  public static final Item SUBMACHINE_GUN = gun("submachine_gun", 900);
  public static final Item BURST_RIFLE = gun("burst_rifle", 900);
  public static final Item REVOLVER = gun("revolver", 800);

  public static final Item IRON_BALL = item("iron_ball", new Item.Settings());
  public static final Item SILVER_BALL = item("silver_ball", new Item.Settings());
  public static final Item IRON_SHOT = item("iron_shot", new Item.Settings());
  public static final Item PISTOL_ROUND = item("pistol_round", new Item.Settings());
  public static final Item SUBSONIC_ROUND = item("subsonic_round", new Item.Settings());
  public static final Item HOLLOW_POINT_ROUND = item("hollow_point_round", new Item.Settings());
  public static final Item ARMOUR_PIERCING_ROUND =
      item("armour_piercing_round", new Item.Settings());

  public static final Item SERVICE_MAGAZINE =
      register("service_magazine", new MagazineItem(new Item.Settings(), 12, PISTOL_ROUNDS));
  public static final Item SMG_MAGAZINE =
      register("smg_magazine", new MagazineItem(new Item.Settings(), 30, PISTOL_ROUNDS));

  public static final Item CARTRIDGE_BOX =
      item(
          "cartridge_box",
          new Item.Settings()
              .maxCount(1)
              .component(DataComponentTypes.BUNDLE_CONTENTS, BundleContentsComponent.DEFAULT));
  public static final Item CLEANING_KIT = item("cleaning_kit", new Item.Settings().maxDamage(32));
  public static final Item SUPPRESSOR = item("suppressor", new Item.Settings().maxDamage(150));
  public static final Item WORN_SUPPRESSOR = item("worn_suppressor", new Item.Settings());
  public static final Item EXTENDED_MAGAZINE = item("extended_magazine", new Item.Settings());
  public static final Item DRUM_MAGAZINE = item("drum_magazine", new Item.Settings());
  public static final Item SPEEDLOADER = item("speedloader", new Item.Settings());

  @Override
  public void onInitialize() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }

  private static Item gun(final String name, final int durability) {
    return register(name, new GunItem(id(name), new Item.Settings().maxDamage(durability)));
  }

  private static Item item(final String name, final Item.Settings settings) {
    return register(name, new Item(settings));
  }

  private static Item register(final String name, final Item item) {
    return Registry.register(Registries.ITEM, id(name), item);
  }
}
