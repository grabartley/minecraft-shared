package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.bleed.WoundStage;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.WoundLook;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

public final class WoundLooks {

  public static final WoundLook FRESH = module("fresh");
  public static final WoundLook DRIED = module("dried");
  public static final WoundLook CLOSED = module("closed");
  public static final WoundLook WRAPPED = module("wrapped");

  private WoundLooks() {}

  public static WoundLook of(final GoreLevel gore, final WoundStage stage) {
    if (gore == GoreLevel.OFF) {
      return WRAPPED;
    }
    return switch (stage) {
      case CLOSED -> CLOSED;
      case FRESH -> gore == GoreLevel.REDUCED ? DRIED : FRESH;
    };
  }

  public static Optional<WoundLook> ofPiece(final GoreLevel gore) {
    return gore == GoreLevel.OFF ? Optional.empty() : Optional.of(of(gore, WoundStage.FRESH));
  }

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
                chosen.apply(part, of(gore, WoundStage.of(body.parts().get(part), now))),
                look -> EnumSet.noneOf(BodyPart.class))
            .add(part);
      }
    }
    return looks;
  }

  private static WoundLook module(final String name) {
    return new WoundLook(Gore.id("textures/entity/wound/" + name + ".png"));
  }
}
