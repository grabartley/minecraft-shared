package com.grahambartley.shared.awareness.client.hud;

import com.grahambartley.shared.awareness.Awareness;
import net.minecraft.util.Identifier;

final class Sprites {

  static final Identifier DIAMOND = sprite("marker_diamond");
  static final Identifier FILL = sprite("marker_fill");
  static final Identifier QUESTION = sprite("marker_question");
  static final Identifier EXCLAMATION = sprite("marker_exclamation");
  static final Identifier CHEVRON_UP = sprite("chevron_up");
  static final Identifier CHEVRON_DOWN = sprite("chevron_down");
  static final int CHEVRON_WIDTH = 5;
  static final int CHEVRON_HEIGHT = 4;

  private Sprites() {}

  private static Identifier sprite(final String name) {
    return Awareness.id("awareness/" + name);
  }
}
