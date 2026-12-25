package com.grahambartley.shared.journal.client.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import com.google.gson.Gson;
import com.grahambartley.shared.journal.client.api.LivePage;
import com.grahambartley.shared.journal.client.api.PageView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;
import vazkii.patchouli.api.IComponentRenderContext;
import vazkii.patchouli.client.book.gui.GuiBookEntry;

class LivePageComponentTest {

  private static final Identifier TYPE = Identifier.of("live_page_test", "board");
  private static final List<ClickedPage> MADE = new ArrayList<>();

  private static final GuiBookEntry BOOK = OpenBooks.at(100, 50);

  private static final class ClickedPage implements LivePage {

    private final List<String> clicks = new ArrayList<>();
    private final List<String> drawn = new ArrayList<>();

    @Override
    public void draw(final PageView page) {
      drawn.add(page.mouseX() + "," + page.mouseY());
    }

    @Override
    public boolean click(
        final IComponentRenderContext book, final double x, final double y, final int button) {
      clicks.add(x + "," + y + "," + button);
      return true;
    }
  }

  @BeforeAll
  static void register() {
    LivePageComponent.add(
        TYPE,
        () -> {
          final ClickedPage page = new ClickedPage();
          MADE.add(page);
          return page;
        });
  }

  private static LivePageComponent opened() {
    final LivePageComponent component =
        new Gson().fromJson("{\"live\": \"" + TYPE + "\"}", LivePageComponent.class);
    component.onVariablesAvailable(value -> value, null);
    return component;
  }

  @Test
  @DisplayName("every page of a type in a book gets a page object of its own")
  void ownPage() {
    final int before = MADE.size();
    opened();
    opened();
    assertEquals(before + 2, MADE.size());
  }

  @Test
  @DisplayName("a page is drawn knowing where on it the mouse is")
  void render() {
    final LivePageComponent component = opened();
    try (MockedStatic<MinecraftClient> client = mockStatic(MinecraftClient.class)) {
      client.when(MinecraftClient::getInstance).thenReturn(mock(MinecraftClient.class));
      component.render(null, BOOK, 0.0F, 112, 90);
    }
    assertEquals(List.of("12,40"), MADE.getLast().drawn);
  }

  @Test
  @DisplayName("a click on the page reaches it with its place on the page")
  void click() {
    final LivePageComponent component = opened();
    assertTrue(component.mouseClicked(BOOK, 112, 90, 1));
    assertEquals(List.of("12.0,40.0,1"), MADE.getLast().clicks);
  }

  @ParameterizedTest(name = "{0}, {1}")
  @DisplayName("a click reaches the page up to its far edges")
  @CsvSource({"100, 50", "215.5, 205.5"})
  void edges(final double x, final double y) {
    assertTrue(opened().mouseClicked(BOOK, x, y, 0));
  }

  @ParameterizedTest(name = "{0}, {1}")
  @DisplayName("a click off the page never reaches it")
  @CsvSource({"99.5, 60", "216, 60", "110, 49.5", "110, 206", "12, 40"})
  void outside(final double x, final double y) {
    final LivePageComponent component = opened();
    assertFalse(component.mouseClicked(BOOK, x, y, 0));
    assertTrue(MADE.getLast().clicks.isEmpty());
  }
}
