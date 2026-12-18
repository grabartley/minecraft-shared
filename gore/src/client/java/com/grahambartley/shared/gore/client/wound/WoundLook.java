package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.bleed.WoundStage;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record WoundLook(Identifier texture) {

  public static final WoundLook FRESH = module("fresh");
  public static final WoundLook DRIED = module("dried");
  public static final WoundLook CLOSED = module("closed");
  public static final WoundLook WRAPPED = module("wrapped");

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

  private static WoundLook module(final String name) {
    return new WoundLook(Gore.id("textures/entity/wound/" + name + ".png"));
  }
}
