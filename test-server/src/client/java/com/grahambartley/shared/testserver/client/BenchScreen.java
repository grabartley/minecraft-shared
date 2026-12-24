package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.menus.client.api.RecipePanelScreen;
import com.grahambartley.shared.menus.client.api.RecipeTab;
import com.grahambartley.shared.testserver.menus.BenchRecipes;
import com.grahambartley.shared.testserver.menus.BenchScreenHandler;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

final class BenchScreen extends RecipePanelScreen<BenchScreenHandler> {

  private static final Identifier BACKGROUND =
      Identifier.ofVanilla("textures/gui/container/crafting_table.png");
  private static final int BUTTON_X = 5;
  private static final int BUTTON_Y = 34;

  BenchScreen(final BenchScreenHandler handler, final PlayerInventory inventory, final Text title) {
    super(handler, inventory, title, tabs(inventory.player.getWorld()), BUTTON_X, BUTTON_Y);
    titleX = 29;
  }

  private static List<RecipeTab> tabs(final World world) {
    return List.of(
        tab(world, "building", Items.BRICKS, CraftingRecipeCategory.BUILDING),
        tab(world, "equipment", Items.IRON_AXE, CraftingRecipeCategory.EQUIPMENT),
        tab(world, "redstone", Items.REDSTONE, CraftingRecipeCategory.REDSTONE),
        tab(world, "misc", Items.LAVA_BUCKET, CraftingRecipeCategory.MISC),
        new RecipeTab(
            name("bundles"),
            new ItemStack(Items.ARROW),
            recipe -> recipe.id().equals(BenchRecipes.ARROW_BUNDLE.id())),
        new RecipeTab(name("empty"), new ItemStack(Items.BARRIER), recipe -> false));
  }

  private static RecipeTab tab(
      final World world,
      final String name,
      final Item icon,
      final CraftingRecipeCategory category) {
    return new RecipeTab(
        name(name), new ItemStack(icon), recipe -> BenchRecipes.isIn(world, recipe, category));
  }

  private static Text name(final String tab) {
    return Text.translatable("gb_test_server.bench.tab." + tab);
  }

  @Override
  protected void drawBackground(
      final DrawContext context, final float delta, final int mouseX, final int mouseY) {
    context.drawTexture(BACKGROUND, x, y, 0, 0, backgroundWidth, backgroundHeight);
  }
}
