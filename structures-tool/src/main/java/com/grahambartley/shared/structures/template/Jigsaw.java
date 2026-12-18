package com.grahambartley.shared.structures.template;

public record Jigsaw(
    Pos pos,
    String facing,
    String top,
    String name,
    String target,
    String pool,
    String finalState,
    String joint,
    int priority) {

  public Jigsaw {
    if (!Facing.STEP.containsKey(facing)
        || !Facing.STEP.containsKey(top)
        || vertical(facing) && !Facing.CLOCKWISE.containsKey(top)) {
      throw new IllegalArgumentException(
          "Jigsaw " + name + " faces " + facing + " with top " + top + ", not an orientation");
    }
    finalState = BlockState.full(finalState);
    if (!vertical(facing)) {
      top = "up";
    }
  }

  private static boolean vertical(final String facing) {
    return facing.equals("up") || facing.equals("down");
  }

  public String orientation() {
    return vertical(facing) ? facing + "_" + top : facing + "_up";
  }

  public Jigsaw moved(final Pos to, final String newFinalState) {
    return new Jigsaw(to, facing, top, name, target, pool, newFinalState, joint, priority);
  }
}
