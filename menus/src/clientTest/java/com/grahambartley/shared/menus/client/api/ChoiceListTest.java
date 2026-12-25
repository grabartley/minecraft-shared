package com.grahambartley.shared.menus.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ChoiceListTest {

  private static final ChoiceListSprites SPRITES = ChoiceListSprites.STONECUTTER;
  private static final int LEFT = 200;
  private static final int TOP = 50;
  private static final int LIST_X = LEFT + 10;
  private static final int LIST_Y = TOP + 20;
  private static final int SCROLLER_X = LEFT + 50;

  private final List<Integer> chosen = new ArrayList<>();
  private final DrawContext context = mock(DrawContext.class);
  private final TextRenderer text = mock(TextRenderer.class);
  private List<ItemStack> choices =
      Stream.of(
              Items.APPLE,
              Items.ARROW,
              Items.BOWL,
              Items.BRICK,
              Items.CLOCK,
              Items.COAL,
              Items.FLINT,
              Items.STICK,
              Items.STRING)
          .map(ItemStack::new)
          .toList();
  private boolean accepts = true;

  private final ChoiceList list =
      new ChoiceList(
          new ChoiceListLayout(10, 20, 2, 3, 50, 20),
          SPRITES,
          () -> choices,
          () -> 1,
          index -> {
            chosen.add(index);
            return accepts;
          });

  @BeforeEach
  void place() {
    list.placeOn(LEFT, TOP);
  }

  @Test
  void onlyTheRowsInViewAreDrawn() {
    list.draw(context, text, 0, 0);

    verify(context, times(6)).drawItem(any(ItemStack.class), anyInt(), anyInt());
    verify(context).drawItem(choices.get(0), LIST_X, LIST_Y + 1);
    verify(context).drawItem(choices.get(5), LIST_X + 16, LIST_Y + 37);
    verify(context, times(6)).drawItemInSlot(eq(text), any(ItemStack.class), anyInt(), anyInt());
    verify(context).drawItemInSlot(text, choices.get(5), LIST_X + 16, LIST_Y + 37);
    verify(context).drawGuiTexture(SPRITES.scroller(), SCROLLER_X, LIST_Y, 12, 15);
  }

  @Test
  void thePickedAndHoveredChoicesLookDifferent() {
    list.draw(context, text, LIST_X, LIST_Y);

    verify(context).drawGuiTexture(SPRITES.hovered(), LIST_X, LIST_Y, 16, 18);
    verify(context).drawGuiTexture(SPRITES.picked(), LIST_X + 16, LIST_Y, 16, 18);
    verify(context, times(4))
        .drawGuiTexture(eq(SPRITES.idle()), anyInt(), anyInt(), anyInt(), anyInt());
  }

  @Test
  void theWheelScrollsWhatIsDrawnAndWhatAClickPicks() {
    assertTrue(list.wheel(-1));
    list.draw(context, text, 0, 0);

    verify(context, never()).drawItem(eq(choices.get(1)), anyInt(), anyInt());
    verify(context).drawItem(choices.get(2), LIST_X, LIST_Y + 1);
    assertTrue(list.click(LIST_X, LIST_Y));
    assertEquals(List.of(2), chosen);
  }

  @Test
  void aRefusedChoiceLeavesTheClickToTheScreen() {
    accepts = false;

    assertFalse(list.click(LIST_X, LIST_Y));
    assertEquals(List.of(0), chosen);
  }

  @Test
  void draggingTheScrollerGoesToTheEnd() {
    assertTrue(list.click(SCROLLER_X, LIST_Y));
    assertTrue(list.drag(LIST_Y + 54));
    list.draw(context, text, 0, 0);

    verify(context).drawGuiTexture(SPRITES.scroller(), SCROLLER_X, LIST_Y + 39, 12, 15);
    verify(context).drawItem(choices.get(8), LIST_X, LIST_Y + 37);
    list.release();
    assertFalse(list.drag(LIST_Y));
    assertEquals(List.of(), chosen);
  }

  @Test
  void aShortListHasNothingToScroll() {
    choices = choices.subList(0, 2);
    list.draw(context, text, 0, 0);

    verify(context).drawGuiTexture(SPRITES.scrollerDisabled(), SCROLLER_X, LIST_Y, 12, 15);
    assertFalse(list.click(SCROLLER_X, LIST_Y));
    assertFalse(list.wheel(-1));
  }

  @Test
  void theTooltipIsForTheChoiceUnderTheMouse() {
    list.drawTooltip(context, text, LIST_X + 16, LIST_Y);
    list.drawTooltip(context, text, LEFT, TOP);

    verify(context, times(1))
        .drawItemTooltip(any(TextRenderer.class), any(ItemStack.class), anyInt(), anyInt());
    verify(context).drawItemTooltip(text, choices.get(1), LIST_X + 16, LIST_Y);
  }
}
