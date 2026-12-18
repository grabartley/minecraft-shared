package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.bleed.WoundStage;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

public final class WoundLooks {

  private WoundLooks() {}

  public static Map<WoundLook, Set<BodyPart>> byLook(
      final BodyState body,
      final long now,
      final GoreLevel gore,
      final BiFunction<BodyPart, WoundLook, WoundLook> chosen) {
    final Map<WoundLook, Set<BodyPart>> looks = new LinkedHashMap<>();
    for (final BodyPart part : BodyPart.values()) {
      if (body.missing(part)) {
        looks
            .computeIfAbsent(
                chosen.apply(part, WoundLook.of(gore, WoundStage.of(body.parts().get(part), now))),
                look -> EnumSet.noneOf(BodyPart.class))
            .add(part);
      }
    }
    return looks;
  }
}
