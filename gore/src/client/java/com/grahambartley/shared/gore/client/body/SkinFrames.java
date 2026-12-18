package com.grahambartley.shared.gore.client.body;

import java.util.ArrayList;
import java.util.List;

public final class SkinFrames {

  private Object model;
  private List<ModelSkins.Skin> drawing = new ArrayList<>();
  private List<ModelSkins.Skin> drawn = List.of();

  public void begin(final Object next) {
    drawn = model == next ? List.copyOf(drawing) : List.of();
    model = next;
    drawing = new ArrayList<>();
  }

  public void add(final Object drawnWith, final ModelSkins.Skin skin) {
    if (model != null && model == drawnWith) {
      drawing.add(skin);
    }
  }

  public List<ModelSkins.Skin> drawn() {
    return drawn;
  }
}
