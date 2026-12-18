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

  public String orientation() {
    return facing.equals("up") || facing.equals("down") ? facing + "_" + top : facing + "_up";
  }

  public Jigsaw moved(final Pos to, final String newFinalState) {
    return new Jigsaw(to, facing, top, name, target, pool, newFinalState, joint, priority);
  }
}
