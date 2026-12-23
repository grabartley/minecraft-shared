package com.grahambartley.shared.skills.client.screen;

import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.navigation.GuiNavigation;
import net.minecraft.client.gui.navigation.GuiNavigationPath;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;

final class ScreenPart implements Element, Selectable {

  private final Target target;
  private final ScreenRect place;
  private final Predicate<Target> pointed;
  private final BiConsumer<Target, NarrationMessageBuilder> narration;
  private boolean focused;

  ScreenPart(
      final Target target,
      final ScreenRect place,
      final Predicate<Target> pointed,
      final BiConsumer<Target, NarrationMessageBuilder> narration) {
    this.target = target;
    this.place = place;
    this.pointed = pointed;
    this.narration = narration;
  }

  Target target() {
    return target;
  }

  @Override
  public void setFocused(final boolean focus) {
    focused = focus;
  }

  @Override
  public boolean isFocused() {
    return focused;
  }

  @Override
  public ScreenRect getNavigationFocus() {
    return place;
  }

  @Override
  public GuiNavigationPath getNavigationPath(final GuiNavigation navigation) {
    return focused ? null : GuiNavigationPath.of(this);
  }

  @Override
  public SelectionType getType() {
    if (focused) {
      return SelectionType.FOCUSED;
    }
    return pointed.test(target) ? SelectionType.HOVERED : SelectionType.NONE;
  }

  @Override
  public void appendNarrations(final NarrationMessageBuilder builder) {
    narration.accept(target, builder);
  }
}
