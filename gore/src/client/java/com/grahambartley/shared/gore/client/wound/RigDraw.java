package com.grahambartley.shared.gore.client.wound;

public enum RigDraw {
  SKIP(false, false),
  CHILDREN(false, true),
  ALL(true, true);

  private final boolean cubes;
  private final boolean descends;

  RigDraw(final boolean cubes, final boolean descends) {
    this.cubes = cubes;
    this.descends = descends;
  }

  public boolean cubes() {
    return cubes;
  }

  public boolean descends() {
    return descends;
  }
}
