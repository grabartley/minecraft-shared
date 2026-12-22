package com.grahambartley.shared.gore.body;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;

public final class TestBodies {

  private TestBodies() {}

  public static BodyState lost(final String parts) {
    BodyState body = BodyState.WHOLE;
    for (final String part : parts.split(" ")) {
      if (part.endsWith("*")) {
        body = body.fit(BodyPart.valueOf(part.substring(0, part.length() - 1)), 0L);
      } else if (!part.isEmpty()) {
        body = body.cut(BodyPart.valueOf(part), 0L, 0);
      }
    }
    return body;
  }
}
