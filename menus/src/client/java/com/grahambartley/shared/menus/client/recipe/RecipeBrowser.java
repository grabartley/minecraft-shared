package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.client.api.RecipeTab;
import com.grahambartley.shared.menus.recipe.RecipeFit;
import com.grahambartley.shared.menus.recipe.Stock;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.item.ItemStack;

final class RecipeBrowser {

  private final StationGrid grid;
  private final RecipeFit.CellRoom room;
  private final List<RecipeTab> tabs;
  private final Supplier<?> loadedRecipes;
  private final Supplier<List<StationRecipe>> stationRecipes;
  private final Supplier<List<ItemStack>> stacks;
  private Object listedFrom;
  private List<StationRecipe> recipes = List.of();
  private List<ItemStack> counted = List.of();
  private List<RecipeTab> filledTabs = List.of();
  private RecipeTab tab;
  private String search = "";
  private List<ListedRecipe> listed = List.of();
  private Pages pages = new Pages(0, 0);
  private boolean stale = true;

  RecipeBrowser(
      final StationGrid grid,
      final RecipeFit.CellRoom room,
      final List<RecipeTab> tabs,
      final Supplier<?> loadedRecipes,
      final Supplier<List<StationRecipe>> stationRecipes,
      final Supplier<List<ItemStack>> stacks) {
    this.grid = grid;
    this.room = room;
    this.tabs = tabs;
    this.tab = tabs.getFirst();
    this.loadedRecipes = loadedRecipes;
    this.stationRecipes = stationRecipes;
    this.stacks = stacks;
  }

  void refresh() {
    listedFrom = null;
  }

  boolean update() {
    final Object loaded = loadedRecipes.get();
    if (listedFrom != loaded) {
      listedFrom = loaded;
      recipes = List.copyOf(stationRecipes.get());
      filledTabs =
          tabs.stream().filter(each -> recipes.stream().anyMatch(each.holds()::test)).toList();
      if (!filledTabs.contains(tab)) {
        tab = filledTabs.isEmpty() ? tabs.getFirst() : filledTabs.getFirst();
      }
      stale = true;
    }
    final List<ItemStack> now = stacks.get();
    if (!sameStacks(counted, now)) {
      counted = now.stream().map(ItemStack::copy).toList();
      stale = true;
    }
    if (!stale) {
      return false;
    }
    stale = false;
    list();
    return true;
  }

  private void list() {
    final Stock stock = Stock.of(counted);
    final List<ListedRecipe> found =
        recipes.stream()
            .filter(tab.holds())
            .filter(this::matchesSearch)
            .map(recipe -> ListedRecipe.of(recipe, grid, stock, room))
            .toList();
    listed =
        Stream.concat(
                found.stream().filter(ListedRecipe::canMake),
                found.stream().filter(recipe -> !recipe.canMake()))
            .toList();
    pages = new Pages(listed.size(), pages.page());
  }

  private boolean matchesSearch(final StationRecipe recipe) {
    return search.isEmpty()
        || recipe.result().getName().getString().toLowerCase(Locale.ROOT).contains(search);
  }

  private static boolean sameStacks(final List<ItemStack> before, final List<ItemStack> now) {
    return before.size() == now.size()
        && IntStream.range(0, now.size())
            .allMatch(index -> ItemStack.areEqual(before.get(index), now.get(index)));
  }

  void search(final String text) {
    final String wanted = text.strip().toLowerCase(Locale.ROOT);
    if (!wanted.equals(search)) {
      search = wanted;
      startOver();
    }
  }

  void choose(final RecipeTab chosen) {
    if (chosen != tab) {
      tab = chosen;
      startOver();
    }
  }

  private void startOver() {
    pages = new Pages(0, 0);
    stale = true;
  }

  void turn(final int by) {
    pages = new Pages(listed.size(), pages.page() + by);
  }

  Pages pages() {
    return pages;
  }

  List<ListedRecipe> shown() {
    return pages.shown(listed);
  }

  List<RecipeTab> filledTabs() {
    return filledTabs;
  }

  RecipeTab tab() {
    return tab;
  }
}
