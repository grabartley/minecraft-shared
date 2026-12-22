package com.grahambartley.shared.controls.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.impl.AnyOf;
import com.grahambartley.shared.controls.impl.HoldingInMainHand;
import com.grahambartley.shared.controls.impl.HoldingItem;
import com.grahambartley.shared.controls.impl.HoldingTag;
import com.grahambartley.shared.controls.impl.InWorld;
import com.grahambartley.shared.controls.impl.ScreenOpen;
import java.util.Arrays;
import java.util.HashSet;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;

public final class Conditions {

  private Conditions() {}

  public static Condition inWorld() {
    return InWorld.INSTANCE;
  }

  public static Condition screen(final Class<? extends Screen> type) {
    return new ScreenOpen(type);
  }

  public static Condition holdingTag(final TagKey<Item> tag) {
    return new HoldingTag(tag);
  }

  public static Condition holdingItem(final Class<? extends Item> type) {
    return new HoldingItem(type);
  }

  public static Condition holdingInMainHand(final Class<? extends Item> type) {
    return new HoldingInMainHand(type);
  }

  public static Condition anyOf(final Condition... conditions) {
    return new AnyOf(new HashSet<>(Arrays.asList(conditions)));
  }
}
