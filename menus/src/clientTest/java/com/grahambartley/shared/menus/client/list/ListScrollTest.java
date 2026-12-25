package com.grahambartley.shared.menus.client.list;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.client.api.ChoiceListLayout;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ListScrollTest {

  private static final int FITS = 6;
  private static final int TWO_ROWS_HIDDEN = 9;
  private static final double BOTTOM = 500;

  private final ListScroll scroll =
      new ListScroll(new ListGeometry(new ChoiceListLayout(0, 0, 2, 3, 40, 0)));

  private static List<ItemStack> nine(final Item item, final int count) {
    return Collections.nCopies(TWO_ROWS_HIDDEN, new ItemStack(item, count));
  }

  @Test
  void eachNotchOfTheWheelMovesOneRow() {
    assertTrue(scroll.wheel(TWO_ROWS_HIDDEN, -1));
    assertEquals(0.5, scroll.amount());
    assertTrue(scroll.wheel(TWO_ROWS_HIDDEN, -5));
    assertEquals(1, scroll.amount());
    assertTrue(scroll.wheel(TWO_ROWS_HIDDEN, 1));
    assertEquals(0.5, scroll.amount());
  }

  @Test
  void aListThatFitsDoesNotScroll() {
    assertFalse(scroll.wheel(FITS, -1));
    assertFalse(scroll.grab(FITS, BOTTOM));
    assertEquals(0, scroll.amount());
  }

  @Test
  void aDragOnlyWorksWhileTheScrollerIsHeld() {
    assertFalse(scroll.drag(TWO_ROWS_HIDDEN, BOTTOM));
    assertTrue(scroll.grab(TWO_ROWS_HIDDEN, 0));
    assertTrue(scroll.drag(TWO_ROWS_HIDDEN, BOTTOM));
    assertEquals(1, scroll.amount());
    scroll.release();
    assertFalse(scroll.drag(TWO_ROWS_HIDDEN, 0));
    assertEquals(1, scroll.amount());
  }

  @Test
  void pressingTheScrollerDoesNotMoveIt() {
    scroll.wheel(TWO_ROWS_HIDDEN, -1);
    assertTrue(scroll.grab(TWO_ROWS_HIDDEN, 32));
    assertEquals(0.5, scroll.amount(), 1.0e-9);
    assertTrue(scroll.drag(TWO_ROWS_HIDDEN, 32 + 19.5));
    assertEquals(1, scroll.amount(), 1.0e-9);
  }

  @Test
  void pressingTheTrackBringsTheScrollerThere() {
    assertTrue(scroll.grab(TWO_ROWS_HIDDEN, 27));
    assertEquals(0.5, scroll.amount(), 1.0e-9);
  }

  @Test
  void aLongerListOfTheSameItemStartsAtTheTopAgain() {
    scroll.follow(nine(Items.ARROW, 1));
    scroll.wheel(TWO_ROWS_HIDDEN, -1);
    scroll.follow(Collections.nCopies(TWO_ROWS_HIDDEN + 1, new ItemStack(Items.ARROW)));

    assertEquals(0, scroll.amount());
  }

  @Test
  void theSameItemWithOtherComponentsStartsAtTheTopAgain() {
    final ItemStack worn = new ItemStack(Items.IRON_SWORD);
    worn.setDamage(5);
    scroll.follow(nine(Items.IRON_SWORD, 1));
    scroll.wheel(TWO_ROWS_HIDDEN, -1);
    scroll.follow(Collections.nCopies(TWO_ROWS_HIDDEN, worn));

    assertEquals(0, scroll.amount());
  }

  @Test
  void otherChoicesStartAtTheTopAgain() {
    scroll.follow(nine(Items.ARROW, 1));
    scroll.grab(TWO_ROWS_HIDDEN, BOTTOM);
    scroll.follow(nine(Items.STICK, 1));

    assertEquals(0, scroll.amount());
    assertFalse(scroll.drag(TWO_ROWS_HIDDEN, BOTTOM));
  }

  @Test
  void theSameChoicesInOtherAmountsStayWhereTheyWere() {
    scroll.follow(nine(Items.ARROW, 1));
    scroll.wheel(TWO_ROWS_HIDDEN, -1);
    scroll.follow(nine(Items.ARROW, 24));

    assertEquals(0.5, scroll.amount());
  }
}
