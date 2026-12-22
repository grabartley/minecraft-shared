package com.grahambartley.shared.guns;

import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.item.GunItem;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class TestItems {

  public static final String NAMESPACE = "test_guns";
  public static final int SUPPRESSOR_USES = 2;
  public static final Identifier PISTOL_ID = Identifier.of(NAMESPACE, "pistol");

  public static final GunItem PISTOL =
      register("pistol", new GunItem(PISTOL_ID, new Item.Settings()));
  public static final Item SUPPRESSOR =
      register("suppressor", new Item(new Item.Settings().maxDamage(SUPPRESSOR_USES)));
  public static final Item WORN_SUPPRESSOR =
      register("worn_suppressor", new Item(new Item.Settings()));

  private TestItems() {}

  public static void register() {}

  public static ItemMatch match(final Item item) {
    return ItemMatch.item(Registries.ITEM.getId(item));
  }

  public static List<ItemStack> feed(final int rounds) {
    return rounds == 0 ? List.of() : List.of(new ItemStack(Items.IRON_NUGGET, rounds));
  }

  private static <T extends Item> T register(final String path, final T item) {
    return Registry.register(Registries.ITEM, Identifier.of(NAMESPACE, path), item);
  }
}
