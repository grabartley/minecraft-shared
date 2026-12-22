package com.grahambartley.shared.controls.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.controls.impl.AnyOf;
import com.grahambartley.shared.controls.impl.FakeSituation;
import com.grahambartley.shared.controls.impl.HoldingInMainHand;
import com.grahambartley.shared.controls.impl.HoldingItem;
import com.grahambartley.shared.controls.impl.HoldingTag;
import com.grahambartley.shared.controls.impl.InWorld;
import com.grahambartley.shared.controls.impl.ScreenOpen;
import java.util.Set;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.SwordItem;
import net.minecraft.registry.tag.TagKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionsTest {

  @Test
  @DisplayName("each factory makes the condition it names")
  void makes() {
    assertSame(InWorld.INSTANCE, Conditions.inWorld());
    assertEquals(new ScreenOpen(InventoryScreen.class), Conditions.screen(InventoryScreen.class));
    assertEquals(new HoldingTag(FakeSituation.GUNS), Conditions.holdingTag(FakeSituation.GUNS));
    assertEquals(new HoldingItem(SwordItem.class), Conditions.holdingItem(SwordItem.class));
    assertEquals(
        new HoldingInMainHand(SwordItem.class), Conditions.holdingInMainHand(SwordItem.class));
    assertEquals(
        new AnyOf(Set.of(InWorld.INSTANCE, new HoldingItem(SwordItem.class))),
        Conditions.anyOf(
            Conditions.inWorld(), Conditions.holdingItem(SwordItem.class), Conditions.inWorld()));
  }

  @Test
  @DisplayName("a missing screen class, tag or item class is refused")
  void refusesNull() {
    assertThrows(NullPointerException.class, () -> Conditions.screen(null));
    assertThrows(NullPointerException.class, () -> Conditions.holdingTag((TagKey<Item>) null));
    assertThrows(NullPointerException.class, () -> Conditions.holdingItem(null));
    assertThrows(NullPointerException.class, () -> Conditions.holdingInMainHand(null));
  }
}
