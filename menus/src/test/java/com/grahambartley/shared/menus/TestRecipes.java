package com.grahambartley.shared.menus;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class TestRecipes {

  private TestRecipes() {}

  public static Identifier id(final String path) {
    return Identifier.of("test", path);
  }

  public static StationIngredient need(final int count, final ItemConvertible... items) {
    return new StationIngredient(Ingredient.ofItems(items), count);
  }

  public static StationIngredient named(final Item item, final String name) {
    return StationIngredient.one(
        DefaultCustomIngredients.components(
            Ingredient.ofItems(item),
            changes -> changes.add(DataComponentTypes.CUSTOM_NAME, Text.literal(name))));
  }

  public static ItemStack namedStack(final Item item, final String name) {
    final ItemStack stack = new ItemStack(item);
    stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
    return stack;
  }

  public static StationRecipe making(final Item result, final StationIngredient... ingredients) {
    return StationRecipe.shapeless(
        id(result.toString().replace(':', '/')), new ItemStack(result), List.of(ingredients));
  }

  public static List<String> described(final List<ItemStack> stacks) {
    return stacks.stream().map(ItemStack::toString).toList();
  }

  public static List<ItemStack> stacks(final ItemStack... stacks) {
    return Arrays.asList(stacks);
  }
}
