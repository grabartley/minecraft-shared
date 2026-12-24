package com.grahambartley.shared.menus.client.recipe;

import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class RecipeButton extends PressableWidget {

  static final int SIZE = 25;

  private static final Identifier CAN_MAKE = Identifier.ofVanilla("recipe_book/slot_craftable");
  private static final Identifier CANNOT_MAKE =
      Identifier.ofVanilla("recipe_book/slot_uncraftable");
  private static final int ITEM_INSET = 4;
  private static final int ITEM = 16;
  private static final int GREY = 0xA0555555;
  private static final int OUTLINE = 0xFFFFFFFF;

  private final IngredientTurns turns;
  private final Consumer<ListedRecipe> onPress;
  private ListedRecipe listed;
  private Text described;

  RecipeButton(final IngredientTurns turns, final Consumer<ListedRecipe> onPress) {
    super(0, 0, SIZE, SIZE, ScreenTexts.EMPTY);
    this.turns = turns;
    this.onPress = onPress;
    this.visible = false;
  }

  void show(final ListedRecipe shown) {
    listed = shown;
    visible = true;
    described = null;
    setTooltip(null);
    setMessage(shown.recipe().result().getName());
  }

  void hide() {
    visible = false;
  }

  @Override
  public void onPress() {
    onPress.accept(listed);
  }

  @Override
  protected void renderWidget(
      final DrawContext context, final int mouseX, final int mouseY, final float delta) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final ItemStack result = listed.recipe().result();
    final int x = getX() + ITEM_INSET;
    final int y = getY() + ITEM_INSET;
    context.drawGuiTexture(
        listed.canMake() ? CAN_MAKE : CANNOT_MAKE, getX(), getY(), getWidth(), getHeight());
    context.drawItemWithoutEntity(result, x, y);
    if (!listed.canMake()) {
      context.fill(RenderLayer.getGuiGhostRecipeOverlay(), x, y, x + ITEM, y + ITEM, GREY);
    }
    context.drawItemInSlot(client.textRenderer, result, x, y);
    if (isHovered() || KeyboardFocus.isOn(this)) {
      context.drawBorder(getX(), getY(), getWidth(), getHeight(), OUTLINE);
      describe(client, result);
    }
  }

  private void describe(final MinecraftClient client, final ItemStack result) {
    final Text words =
        RecipeWords.tooltip(listed, Screen.getTooltipFromItem(client, result), turns);
    if (!words.equals(described)) {
      described = words;
      setTooltip(Tooltip.of(words, RecipeWords.narration(listed)));
    }
  }

  @Override
  protected MutableText getNarrationMessage() {
    return Text.translatable("narration.recipe", getMessage());
  }

  @Override
  protected void appendClickableNarrations(final NarrationMessageBuilder builder) {
    appendDefaultNarrations(builder);
  }
}
