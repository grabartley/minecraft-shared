package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.making;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.client.api.RecipeTab;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecipeBrowserTest {

  private static final RecipeTab ALL = tab("All", Items.CHEST, true);
  private static final RecipeTab NOTHING = tab("Nothing", Items.BARRIER, false);
  private static final RecipeTab TORCHES =
      new RecipeTab(
          Text.literal("Torches"),
          new ItemStack(Items.TORCH),
          recipe -> recipe.result().isOf(Items.TORCH));

  private Object loaded = new Object();
  private ItemStack held = new ItemStack(Items.STICK);
  private List<StationRecipe> recipes =
      List.of(
          making(Items.TORCH, need(1, Items.COAL)),
          making(Items.BOW, need(1, Items.STICK)),
          making(Items.LEVER, need(1, Items.COBBLESTONE)),
          making(Items.LADDER, need(1, Items.STICK)));
  private final RecipeBrowser browser =
      new RecipeBrowser(
          new StationGrid(0, 3, 3),
          (cell, stack) -> 64,
          List.of(NOTHING, ALL, TORCHES),
          () -> loaded,
          () -> recipes,
          () -> List.of(held));

  private static RecipeTab tab(final String name, final Item icon, final boolean holds) {
    return new RecipeTab(Text.literal(name), new ItemStack(icon), recipe -> holds);
  }

  private List<Item> listed() {
    browser.update();
    return browser.shown().stream().map(shown -> shown.recipe().result().getItem()).toList();
  }

  @Test
  void whatCanBeMadeComesFirstAndEachGroupKeepsTheModsOrder() {
    assertEquals(List.of(Items.BOW, Items.LADDER, Items.TORCH, Items.LEVER), listed());
  }

  @Test
  void aTabWithNoRecipesIsLeftOut() {
    browser.update();
    assertEquals(List.of(ALL, TORCHES), browser.filledTabs());
    assertSame(ALL, browser.tab());
  }

  @Test
  void choosingATabShowsOnlyItsRecipes() {
    browser.update();
    browser.choose(TORCHES);
    assertEquals(List.of(Items.TORCH), listed());
  }

  @Test
  void theSearchMatchesPartOfAName() {
    browser.search("  LE");
    assertEquals(List.of(Items.LEVER), listed());
    browser.search("");
    assertEquals(4, listed().size());
    browser.search("nothing like this");
    assertEquals(List.of(), listed());
  }

  @Test
  void theListIsWorkedOutAgainOnlyWhenSomethingChanges() {
    assertTrue(browser.update());
    assertFalse(browser.update());

    held = held.copy();
    assertFalse(browser.update());
    held.setCount(2);
    assertTrue(browser.update());
    assertFalse(browser.update());

    browser.search("");
    assertFalse(browser.update());
    browser.search("bow");
    assertTrue(browser.update());

    browser.choose(ALL);
    assertFalse(browser.update());
    browser.choose(TORCHES);
    assertTrue(browser.update());

    loaded = new Object();
    assertTrue(browser.update());
    assertFalse(browser.update());
    browser.refresh();
    assertTrue(browser.update());
  }

  @Test
  void newRecipesReplaceTheOldOnes() {
    browser.update();
    browser.choose(TORCHES);
    recipes = List.of(making(Items.BOW, need(1, Items.STICK)));
    assertEquals(List.of(Items.TORCH), listed());
    loaded = new Object();
    assertEquals(List.of(Items.BOW), listed());
    assertSame(ALL, browser.tab());
  }

  @Test
  void aNewSearchGoesBackToTheFirstPageAndNewItemsDoNot() {
    recipes =
        IntStream.range(0, 45)
            .mapToObj(
                index ->
                    StationRecipe.shapeless(
                        Identifier.of("test", "bow_" + index),
                        new ItemStack(Items.BOW),
                        List.of(need(1, Items.STICK))))
            .toList();
    browser.update();
    browser.turn(1);
    browser.turn(1);
    browser.turn(1);
    assertEquals(2, browser.pages().page());
    assertEquals(5, browser.shown().size());

    held = new ItemStack(Items.STICK, 9);
    browser.update();
    assertEquals(2, browser.pages().page());

    browser.search("bow");
    browser.update();
    assertEquals(0, browser.pages().page());
  }
}
