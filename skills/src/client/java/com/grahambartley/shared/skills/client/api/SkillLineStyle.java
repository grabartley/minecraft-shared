package com.grahambartley.shared.skills.client.api;

import java.util.Objects;
import java.util.Optional;

public record SkillLineStyle(
    Optional<SkillStroke> edge, SkillStroke unlit, SkillStroke lit, int reach) {

  public SkillLineStyle {
    Objects.requireNonNull(edge, "edge");
    Objects.requireNonNull(unlit, "unlit");
    Objects.requireNonNull(lit, "lit");
    if (reach < 0) {
      throw new IllegalArgumentException("A line's reach must be 0 or more: " + reach);
    }
  }

  public static SkillLineStyle of(final SkillStroke unlit, final SkillStroke lit) {
    return new SkillLineStyle(Optional.empty(), unlit, lit, 0);
  }

  public SkillLineStyle withEdge(final SkillStroke stroke) {
    return new SkillLineStyle(Optional.of(stroke), unlit, lit, reach);
  }

  public SkillLineStyle reaching(final int pixels) {
    return new SkillLineStyle(edge, unlit, lit, pixels);
  }
}
