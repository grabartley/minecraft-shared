package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.client.api.RecipeTab;
import com.grahambartley.shared.menus.recipe.FillGridPayload;
import com.grahambartley.shared.menus.recipe.StationSlots;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.ButtonTextures;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class RecipePanel {

  private static final PanelMemory MEMORY =
      new PanelMemory(FabricLoader.getInstance().getConfigDir());

  private static final Identifier BACKGROUND = Identifier.ofVanilla("textures/gui/recipe_book.png");
  private static final ButtonTextures NEXT = sprites("page_forward");
  private static final ButtonTextures PREVIOUS = sprites("page_backward");
  private static final Text SHOW = Text.translatable("gb_menus.recipes.show");
  private static final Text HIDE = Text.translatable("gb_menus.recipes.hide");
  private static final Text SEARCH_HINT =
      Text.translatable("gui.recipebook.search_hint")
          .formatted(Formatting.ITALIC)
          .formatted(Formatting.GRAY);

  private static final float RAISED = 100.0f;
  private static final int WHITE = 0xFFFFFF;
  private static final int BUTTON_WIDTH = 20;
  private static final int BUTTON_HEIGHT = 18;
  private static final int BUTTON_GAP = 2;
  private static final int TAB_TOP = 3;
  private static final int SEARCH_LEFT = 25;
  private static final int SEARCH_TOP = 13;
  private static final int SEARCH_WIDTH = 81;
  private static final int SEARCH_HEIGHT = 14;
  private static final int SEARCH_LENGTH = 50;
  private static final int RECIPES_LEFT = 11;
  private static final int RECIPES_TOP = 31;
  private static final int PAGE_WIDTH = 12;
  private static final int PAGE_HEIGHT = 17;
  private static final int PAGE_TOP = 137;
  private static final int PREVIOUS_LEFT = 38;
  private static final int NEXT_LEFT = 93;
  private static final int PAGE_TEXT_CENTRE = 73;
  private static final int PAGE_TEXT_TOP = 141;

  private final MinecraftClient client;
  private final Identifier station;
  private final IngredientTurns turns = new IngredientTurns();
  private final RecipeBrowser browser;
  private final GhostRecipe ghosts;
  private final Runnable recipeClicked;
  private final TexturedButtonWidget button;
  private final TextFieldWidget search;
  private final List<TabButton> tabs;
  private final List<RecipeButton> recipes;
  private final TexturedButtonWidget previous;
  private final TexturedButtonWidget next;
  private final List<ClickableWidget> widgets;
  private PanelPlace place = new PanelPlace(0, 0, 0, false);
  private boolean open;

  public <T extends ScreenHandler & RecipeStation> RecipePanel(
      final MinecraftClient client,
      final T handler,
      final PlayerInventory inventory,
      final List<RecipeTab> tabs,
      final Runnable toggle,
      final Runnable recipeClicked) {
    final StationSlots grid = StationSlots.of(handler, handler.stationGrid());
    this.client = client;
    this.station = handler.stationId();
    this.open = MEMORY.isOpen(station);
    this.recipeClicked = recipeClicked;
    this.ghosts = new GhostRecipe(grid, turns);
    this.browser =
        new RecipeBrowser(
            handler.stationGrid(),
            grid::room,
            tabs,
            () -> inventory.player.getWorld().getRecipeManager().values(),
            handler::stationRecipes,
            () -> Stream.concat(inventory.main.stream(), grid.stacks().stream()).toList());
    this.button =
        new TexturedButtonWidget(
            BUTTON_WIDTH,
            BUTTON_HEIGHT,
            RecipeBookWidget.BUTTON_TEXTURES,
            pressed -> toggle.run(),
            SHOW);
    this.search =
        new TextFieldWidget(
            client.textRenderer,
            0,
            0,
            SEARCH_WIDTH,
            SEARCH_HEIGHT,
            Text.translatable("itemGroup.search"));
    search.setMaxLength(SEARCH_LENGTH);
    search.setEditableColor(WHITE);
    search.setPlaceholder(SEARCH_HINT);
    search.setChangedListener(browser::search);
    this.tabs =
        tabs.stream().map(tab -> new TabButton(tab, browser::tab, browser::choose)).toList();
    this.recipes =
        Stream.generate(() -> new RecipeButton(turns, this::pick)).limit(Pages.SIZE).toList();
    this.previous = pageButton(PREVIOUS, -1, "gb_menus.recipes.previous_page");
    this.next = pageButton(NEXT, 1, "gb_menus.recipes.next_page");
    final List<ClickableWidget> all = new ArrayList<>(List.of(button, search));
    all.addAll(this.tabs);
    all.addAll(recipes);
    all.add(previous);
    all.add(next);
    this.widgets = List.copyOf(all);
  }

  private static ButtonTextures sprites(final String name) {
    return new ButtonTextures(
        Identifier.ofVanilla("recipe_book/" + name),
        Identifier.ofVanilla("recipe_book/" + name + "_highlighted"));
  }

  private TexturedButtonWidget pageButton(
      final ButtonTextures textures, final int by, final String name) {
    return new TexturedButtonWidget(
        PAGE_WIDTH,
        PAGE_HEIGHT,
        textures,
        pressed -> {
          browser.turn(by);
          showPage();
        },
        Text.translatable(name));
  }

  public int place(final int windowWidth, final int windowHeight, final int stationWidth) {
    place = PanelPlace.of(windowWidth, windowHeight, stationWidth, open);
    search.setPosition(place.left() + SEARCH_LEFT, place.top() + SEARCH_TOP);
    for (int index = 0; index < recipes.size(); index++) {
      recipes
          .get(index)
          .setPosition(
              place.left() + RECIPES_LEFT + index % Pages.COLUMNS * RecipeButton.SIZE,
              place.top() + RECIPES_TOP + index / Pages.COLUMNS * RecipeButton.SIZE);
    }
    previous.setPosition(place.left() + PREVIOUS_LEFT, place.top() + PAGE_TOP);
    next.setPosition(place.left() + NEXT_LEFT, place.top() + PAGE_TOP);
    browser.update();
    showPage();
    return place.stationLeft();
  }

  public void placeButton(final int x, final int y) {
    if (place.covers()) {
      button.setPosition(place.left() + PanelPlace.WIDTH + BUTTON_GAP, place.top() + TAB_TOP);
    } else {
      button.setPosition(x, y);
    }
    button.setMessage(open ? HIDE : SHOW);
    button.setTooltip(Tooltip.of(button.getMessage(), null));
  }

  public void update(final float delta) {
    if (!Screen.hasControlDown()) {
      turns.pass(delta);
    }
    if (open && browser.update()) {
      showPage();
    }
  }

  private void showPage() {
    search.visible = open;
    int tabTop = place.top() + TAB_TOP;
    for (final TabButton tab : tabs) {
      tab.visible = open && browser.filledTabs().contains(tab.tab());
      if (tab.visible) {
        tab.setPosition(place.left() - PanelPlace.TABS_WIDTH, tabTop);
        tabTop += TabButton.HEIGHT;
      }
    }
    final List<ListedRecipe> shown = browser.shown();
    for (int index = 0; index < recipes.size(); index++) {
      if (open && index < shown.size()) {
        recipes.get(index).show(shown.get(index));
      } else {
        recipes.get(index).hide();
      }
    }
    previous.visible = open && browser.pages().hasPrevious();
    next.visible = open && browser.pages().hasNext();
  }

  private void pick(final ListedRecipe picked) {
    if (picked.canMake()) {
      ghosts.clear();
      ClientPlayNetworking.send(new FillGridPayload(picked.recipe().id(), Screen.hasShiftDown()));
    } else if (picked.fits()) {
      ghosts.show(picked.cells());
    }
    recipeClicked.run();
  }

  public void draw(
      final DrawContext context, final int mouseX, final int mouseY, final float delta) {
    context.getMatrices().push();
    context.getMatrices().translate(0.0f, 0.0f, RAISED);
    if (open) {
      context.drawTexture(
          BACKGROUND, place.left(), place.top(), 1, 1, PanelPlace.WIDTH, PanelPlace.HEIGHT);
      if (browser.pages().count() > 1) {
        drawPageNumber(context);
      }
    }
    widgets.forEach(widget -> widget.render(context, mouseX, mouseY, delta));
    context.getMatrices().pop();
  }

  private void drawPageNumber(final DrawContext context) {
    final Text number =
        Text.translatable(
            "gui.recipebook.page", browser.pages().page() + 1, browser.pages().count());
    context.drawText(
        client.textRenderer,
        number,
        place.left() + PAGE_TEXT_CENTRE - client.textRenderer.getWidth(number) / 2,
        place.top() + PAGE_TEXT_TOP,
        WHITE,
        false);
  }

  public void drawGhosts(final DrawContext context, final int stationLeft, final int stationTop) {
    ghosts.draw(context, client.textRenderer, stationLeft, stationTop);
  }

  public Optional<ItemStack> ghostIn(final Slot slot) {
    return ghosts.in(slot);
  }

  public void clearGhostsAt(final Slot slot) {
    if (ghosts.isGridSlot(slot)) {
      ghosts.clear();
    }
  }

  public void refresh() {
    browser.refresh();
  }

  public void setOpen(final boolean nowOpen) {
    open = nowOpen;
    MEMORY.remember(station, open);
  }

  public boolean isOpen() {
    return open;
  }

  public boolean coversStation() {
    return place.covers();
  }

  public boolean isSearching() {
    return open && search.isFocused();
  }

  public boolean contains(final double mouseX, final double mouseY) {
    return open
        && mouseX >= place.left()
        && mouseY >= place.top()
        && mouseX < place.left() + PanelPlace.WIDTH
        && mouseY < place.top() + PanelPlace.HEIGHT;
  }

  public boolean isOverWidget(final double mouseX, final double mouseY) {
    return widgets.stream().anyMatch(widget -> widget.isMouseOver(mouseX, mouseY));
  }

  public Optional<ScreenRect> bounds() {
    return open ? Optional.of(place.bounds()) : Optional.empty();
  }

  public TextFieldWidget search() {
    return search;
  }

  public ClickableWidget button() {
    return button;
  }

  public List<ClickableWidget> widgets() {
    return widgets;
  }
}
