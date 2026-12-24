package com.grahambartley.shared.menus.api;

public record StationGrid(int firstSlot, int width, int height) {

  public StationGrid {
    if (firstSlot < 0 || width < 1 || height < 1) {
      throw new IllegalArgumentException(
          "No grid starts at slot " + firstSlot + " and is " + width + " by " + height);
    }
  }

  public int size() {
    return width * height;
  }
}
