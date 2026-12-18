package com.grahambartley.shared.gore.client.body;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.ModelPart;

public final class PartChanges {

  private record Change(ModelPart part, boolean visible) {}

  private final List<Change> changes = new ArrayList<>();

  public void show(final ModelPart part, final boolean visible) {
    if (part.visible != visible) {
      changes.add(new Change(part, part.visible));
      part.visible = visible;
    }
  }

  public void restore() {
    for (int i = changes.size() - 1; i >= 0; i--) {
      final Change change = changes.get(i);
      change.part().visible = change.visible();
    }
    changes.clear();
  }
}
