package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.client.api.RecipeTab;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class TabButton extends PressableWidget {

  static final int WIDTH = 35;
  static final int HEIGHT = 27;

  private static final Identifier IDLE = Identifier.ofVanilla("recipe_book/tab");
  private static final Identifier CHOSEN = Identifier.ofVanilla("recipe_book/tab_selected");
  private static final int ICON_X = 9;
  private static final int ICON_Y = 5;
  private static final int CHOSEN_SHIFT = 2;
  private static final int OUTLINE_WIDTH = 30;
  private static final int OUTLINE = 0xFFFFFFFF;

  private final RecipeTab tab;
  private final Supplier<RecipeTab> chosen;
  private final Consumer<RecipeTab> choose;

  TabButton(
      final RecipeTab tab, final Supplier<RecipeTab> chosen, final Consumer<RecipeTab> choose) {
    super(0, 0, WIDTH, HEIGHT, tab.name());
    this.tab = tab;
    this.chosen = chosen;
    this.choose = choose;
    setTooltip(Tooltip.of(tab.name(), null));
  }

  RecipeTab tab() {
    return tab;
  }

  @Override
  public void onPress() {
    choose.accept(tab);
  }

  @Override
  protected void renderWidget(
      final DrawContext context, final int mouseX, final int mouseY, final float delta) {
    final boolean isChosen = chosen.get() == tab;
    final int x = isChosen ? getX() - CHOSEN_SHIFT : getX();
    context.drawGuiTexture(isChosen ? CHOSEN : IDLE, x, getY(), getWidth(), getHeight());
    context.drawItemWithoutEntity(tab.icon(), x + ICON_X, getY() + ICON_Y);
    if (KeyboardFocus.isOn(this)) {
      context.drawBorder(x, getY(), OUTLINE_WIDTH, getHeight(), OUTLINE);
    }
  }

  @Override
  protected MutableText getNarrationMessage() {
    return Text.translatable("gui.narrate.tab", getMessage());
  }

  @Override
  protected void appendClickableNarrations(final NarrationMessageBuilder builder) {
    appendDefaultNarrations(builder);
  }
}
