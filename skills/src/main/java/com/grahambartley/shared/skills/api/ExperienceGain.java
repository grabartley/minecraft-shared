package com.grahambartley.shared.skills.api;

public record ExperienceGain(double kept, int points) {

  public static final ExperienceGain NONE = new ExperienceGain(0.0, 0);
}
