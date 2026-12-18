package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;

public enum VanillaAnchor {
  BODY,
  RIGHT_LEG,
  LEFT_LEG;

  public static VanillaAnchor of(final BodyPart part) {
    return switch (part) {
      case RIGHT_LEG -> RIGHT_LEG;
      case LEFT_LEG -> LEFT_LEG;
      case HEAD, RIGHT_ARM, LEFT_ARM -> BODY;
    };
  }
}
