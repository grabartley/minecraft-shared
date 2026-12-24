package com.grahambartley.shared.menus.client.api;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.client.recipe.RecipePanel;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public abstract class RecipePanelScreen<T extends ScreenHandler & RecipeStation>
    extends HandledScreen<T> {

  private static final int MOST_TABS = 6;

  private final PlayerInventory inventory;
  private final List<RecipeTab> tabs;
  private final int buttonX;
  private final int buttonY;
  private RecipePanel panel;
  private boolean ignoreTyping;
  private boolean pressedPanel;

  protected RecipePanelScreen(
      final T handler,
      final PlayerInventory inventory,
      final Text title,
      final List<RecipeTab> tabs,
      final int buttonX,
      final int buttonY) {
    super(handler, inventory, title);
    if (tabs.isEmpty() || tabs.size() > MOST_TABS) {
      throw new IllegalArgumentException(
          "A recipe panel has 1 to " + MOST_TABS + " tabs, not " + tabs.size());
    }
    this.inventory = inventory;
    this.tabs = List.copyOf(tabs);
    this.buttonX = buttonX;
    this.buttonY = buttonY;
  }

  protected final boolean panelCoversStation() {
    return panel != null && panel.coversStation();
  }

  public final Optional<ScreenRect> panelBounds() {
    return panel == null ? Optional.empty() : panel.bounds();
  }

  protected final void refreshRecipes() {
    if (panel != null) {
      panel.refresh();
    }
  }

  @Override
  protected void init() {
    super.init();
    if (panel == null) {
      panel = new RecipePanel(client, handler, inventory, tabs, this::toggle, this::recipeClicked);
    }
    x = panel.place(width, height, backgroundWidth);
    panel.placeButton(x + buttonX, y + buttonY);
    panel.widgets().forEach(this::addSelectableChild);
  }

  private void toggle() {
    panel.setOpen(!panel.isOpen());
    clearAndInit();
    setFocused(panel.button());
  }

  private void recipeClicked() {
    if (panel.coversStation()) {
      toggle();
    }
  }

  @Override
  protected <E extends Element & Selectable> E addSelectableChild(final E child) {
    return panelCoversStation() && !panel.widgets().contains(child)
        ? child
        : super.addSelectableChild(child);
  }

  @Override
  public List<? extends Element> children() {
    return panelCoversStation() ? panel.widgets() : super.children();
  }

  @Override
  public void render(
      final DrawContext context, final int mouseX, final int mouseY, final float delta) {
    panel.update(delta);
    if (panel.coversStation()) {
      focusedSlot = null;
      renderBackground(context, mouseX, mouseY, delta);
      panel.draw(context, mouseX, mouseY, delta);
      return;
    }
    super.render(context, mouseX, mouseY, delta);
    panel.drawGhosts(context, x, y);
    panel.draw(context, mouseX, mouseY, delta);
    drawMouseoverTooltip(context, mouseX, mouseY);
  }

  @Override
  protected void drawMouseoverTooltip(
      final DrawContext context, final int mouseX, final int mouseY) {
    super.drawMouseoverTooltip(context, mouseX, mouseY);
    if (focusedSlot != null && handler.getCursorStack().isEmpty()) {
      panel
          .ghostIn(focusedSlot)
          .ifPresent(ghost -> context.drawItemTooltip(textRenderer, ghost, mouseX, mouseY));
    }
  }

  @Override
  public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
    pressedPanel = panel.coversStation() || panel.isOverWidget(mouseX, mouseY);
    if (panel.isSearching() && !panel.search().isMouseOver(mouseX, mouseY)) {
      setFocused(null);
    }
    if (!panel.coversStation()) {
      return super.mouseClicked(mouseX, mouseY, button);
    }
    for (final Element child : panel.widgets()) {
      if (child.mouseClicked(mouseX, mouseY, button)) {
        if (panel.coversStation()) {
          setFocused(child);
        }
        break;
      }
    }
    return true;
  }

  @Override
  public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
    if (pressedPanel) {
      pressedPanel = false;
      setDragging(false);
      return true;
    }
    return super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  protected boolean isPointWithinBounds(
      final int left,
      final int top,
      final int boundsWidth,
      final int boundsHeight,
      final double pointX,
      final double pointY) {
    return !panelCoversStation()
        && super.isPointWithinBounds(left, top, boundsWidth, boundsHeight, pointX, pointY);
  }

  @Override
  protected boolean isClickOutsideBounds(
      final double mouseX, final double mouseY, final int left, final int top, final int button) {
    return !panelCoversStation()
        && !panel.contains(mouseX, mouseY)
        && !panel.isOverWidget(mouseX, mouseY)
        && super.isClickOutsideBounds(mouseX, mouseY, left, top, button);
  }

  @Override
  protected void onMouseClick(
      final Slot slot, final int slotId, final int button, final SlotActionType actionType) {
    super.onMouseClick(slot, slotId, button, actionType);
    if (slot != null) {
      panel.clearGhostsAt(slot);
    }
  }

  @Override
  public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
    ignoreTyping = false;
    if (keyCode == GLFW.GLFW_KEY_ESCAPE && panel.coversStation()) {
      toggle();
      return true;
    }
    if (panel.isSearching() && !leavesSearch(keyCode)) {
      panel.search().keyPressed(keyCode, scanCode, modifiers);
      return true;
    }
    if (panel.isOpen()
        && !(getFocused() instanceof TextFieldWidget)
        && client.options.chatKey.matchesKey(keyCode, scanCode)) {
      ignoreTyping = true;
      setFocused(panel.search());
      return true;
    }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }

  private static boolean leavesSearch(final int keyCode) {
    return keyCode == GLFW.GLFW_KEY_ESCAPE
        || keyCode == GLFW.GLFW_KEY_TAB
        || keyCode == GLFW.GLFW_KEY_UP
        || keyCode == GLFW.GLFW_KEY_DOWN;
  }

  @Override
  public boolean keyReleased(final int keyCode, final int scanCode, final int modifiers) {
    ignoreTyping = false;
    return super.keyReleased(keyCode, scanCode, modifiers);
  }

  @Override
  public boolean charTyped(final char typed, final int modifiers) {
    return !ignoreTyping && super.charTyped(typed, modifiers);
  }
}
