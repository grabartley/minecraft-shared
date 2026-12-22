package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.api.BodyPart;
import java.util.Set;

public record LimbPass(LimbModel model, String suffix, Set<BodyPart> parts) {

  public LimbPass {
    parts = Set.copyOf(parts);
  }

  public static LimbPass of(final LimbModel model, final Set<BodyPart> parts) {
    return new LimbPass(model, "", parts);
  }
}
