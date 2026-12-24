package com.grahambartley.shared.menus;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class TestStation extends ScreenHandler implements RecipeStation {

  public static final StationGrid GRID = new StationGrid(1, 2, 1);

  public final SimpleInventory items = new SimpleInventory(3);
  public boolean usable = true;
  public StationRecipe lastFilled;
  public List<String> gridWhenFilled = List.of();
  private final List<StationRecipe> recipes;

  public TestStation(final StationRecipe... recipes) {
    super(null, 0);
    this.recipes = List.of(recipes);
    for (int index = 0; index < items.size(); index++) {
      addSlot(new Slot(items, index, index * 18, 0));
    }
  }

  @Override
  public Identifier stationId() {
    return TestRecipes.id("station");
  }

  @Override
  public StationGrid stationGrid() {
    return GRID;
  }

  @Override
  public List<StationRecipe> stationRecipes() {
    return recipes;
  }

  @Override
  public void recipeFilled(final ServerPlayerEntity player, final StationRecipe recipe) {
    lastFilled = recipe;
    gridWhenFilled = TestRecipes.described(List.of(items.getStack(1), items.getStack(2)));
  }

  @Override
  public ItemStack quickMove(final PlayerEntity player, final int slot) {
    return ItemStack.EMPTY;
  }

  @Override
  public boolean canUse(final PlayerEntity player) {
    return usable;
  }
}
