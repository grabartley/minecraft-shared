package com.grahambartley.shared.structures.template;

public record Fixture(
    String kind, Pos pos, String block, String facing, String material, int width, int height) {

  public Fixture {
    if (block == null || block.isBlank()) {
      throw new IllegalArgumentException("Fixture " + kind + " needs the block it must keep");
    }
  }

  public static Fixture at(final String kind, final Pos pos, final String block) {
    return new Fixture(kind, pos, block, null, null, 0, 0);
  }

  public Fixture moved(final Pos to) {
    return new Fixture(kind, to, block, facing, material, width, height);
  }
}
