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
    if (!Facing.STEP.containsKey(facing) || !Facing.STEP.containsKey(top)) {
      throw new IllegalArgumentException(
          "Jigsaw " + name + " faces " + facing + " with top " + top + ", not a direction");
    }
  }

  public String orientation() {
    return facing.equals("up") || facing.equals("down") ? facing + "_" + top : facing + "_up";
  }

  public Jigsaw moved(final Pos to, final String newFinalState) {
    return new Jigsaw(to, facing, top, name, target, pool, newFinalState, joint, priority);
  }
}
