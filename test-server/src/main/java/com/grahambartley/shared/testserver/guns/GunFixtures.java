package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunMigration;
import net.fabricmc.api.ModInitializer;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class GunFixtures implements ModInitializer {

  public static final String MOD_ID = "gb_test_server";
  public static final String FIRES_ONLY = MOD_ID + ".fires_only";

  public static final ComponentType<?> LEGACY_GUN = adopted("legacy_gun");

  public static final Item WHEELLOCK_PISTOL = gun("wheellock_pistol", 200);
  public static final Item MUSKETOON = gun("musketoon", 160);
  public static final Item SERVICE_PISTOL = gun("service_pistol", 600);
  public static final Item SUBMACHINE_GUN = gun("submachine_gun", 900);
  public static final Item BURST_RIFLE = gun("burst_rifle", 900);
  public static final Item MACHINE_PISTOL = gun("machine_pistol", 600);
  public static final Item REVOLVER = gun("revolver", 800);
  public static final Item PUMP_SHOTGUN = gun("pump_shotgun", 800);

  public static final Item IRON_BALL = item("iron_ball", new Item.Settings());
  public static final Item SILVER_BALL = item("silver_ball", new Item.Settings());
  public static final Item IRON_SHOT = item("iron_shot", new Item.Settings());
  public static final Item PISTOL_ROUND = item("pistol_round", new Item.Settings());
  public static final Item SUBSONIC_ROUND = item("subsonic_round", new Item.Settings());
  public static final Item HOLLOW_POINT_ROUND = item("hollow_point_round", new Item.Settings());
  public static final Item ARMOUR_PIERCING_ROUND =
      item("armour_piercing_round", new Item.Settings());
  public static final Item RUBBER_ROUND = item("rubber_round", new Item.Settings());
  public static final Item TRACER_ROUND = item("tracer_round", new Item.Settings());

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
  public static final Item FLASHLIGHT = item("flashlight", new Item.Settings());
  public static final Item LASER_SIGHT = item("laser_sight", new Item.Settings());
  public static final Item OUTLINE_SCOPE = item("outline_scope", new Item.Settings());
  public static final Item BAYONET = item("bayonet", new Item.Settings());
  public static final Item FLASH_HIDER = item("flash_hider", new Item.Settings());
  public static final Item LONG_BARREL = item("long_barrel", new Item.Settings());
  public static final Item GOLD_FINISH = item("gold_finish", new Item.Settings());

  public static final Item PISTOL_CASING = item("pistol_casing", new Item.Settings());
  public static final Item SHOT_CASING = item("shot_casing", new Item.Settings());

  @Override
  public void onInitialize() {
    GunEvents.MAY_HANDLE.register(
        (holder, gun, handling) -> !holder.getCommandTags().contains(FIRES_ONLY));
  }

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }

  private static ComponentType<?> adopted(final String name) {
    GunMigration.adoptComponent(id(name));
    return Registries.DATA_COMPONENT_TYPE.get(id(name));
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
