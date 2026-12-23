package com.grahambartley.shared.skills.client.api;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record SkillStroke(int width, int dash, int gap, int colour, Optional<Sprites> sprites) {

  public record Sprites(Identifier across, Identifier down) {

    public Sprites {
      Objects.requireNonNull(across, "across");
      Objects.requireNonNull(down, "down");
    }
  }

  public SkillStroke {
    Objects.requireNonNull(sprites, "sprites");
    if (width < 1 || dash < 0 || gap < 0 || dash == 0 != (gap == 0)) {
      throw new IllegalArgumentException(
          "A stroke needs a width of 1 or more, and a dash and a gap or neither: width "
              + width
              + ", dash "
              + dash
              + ", gap "
              + gap);
    }
  }

  public static SkillStroke solid(final int width, final int colour) {
    return new SkillStroke(width, 0, 0, colour, Optional.empty());
  }

  public static SkillStroke textured(
      final int width, final Identifier across, final Identifier down) {
    return new SkillStroke(width, 0, 0, 0, Optional.of(new Sprites(across, down)));
  }

  public SkillStroke dashed(final int length, final int space) {
    return new SkillStroke(width, length, space, colour, sprites);
  }

  public boolean isDashed() {
    return dash > 0;
  }
}
