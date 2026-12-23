package com.grahambartley.shared.menus.client.api;

import net.minecraft.util.Identifier;

public record ChoiceListSprites(
    Identifier idle,
    Identifier hovered,
    Identifier picked,
    Identifier scroller,
    Identifier scrollerDisabled) {

  public static final ChoiceListSprites STONECUTTER =
      new ChoiceListSprites(
          Identifier.ofVanilla("container/stonecutter/recipe"),
          Identifier.ofVanilla("container/stonecutter/recipe_highlighted"),
          Identifier.ofVanilla("container/stonecutter/recipe_selected"),
          Identifier.ofVanilla("container/stonecutter/scroller"),
          Identifier.ofVanilla("container/stonecutter/scroller_disabled"));
}
