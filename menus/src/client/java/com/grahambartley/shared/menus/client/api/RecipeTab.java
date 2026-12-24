package com.grahambartley.shared.menus.client.api;

import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public record RecipeTab(Text name, ItemStack icon, Predicate<StationRecipe> holds) {

  public RecipeTab {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(holds, "holds");
    icon = icon.copy();
  }
}
