package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.PieceScale;
import java.util.Optional;
import org.joml.Vector3f;

public final class VanillaScale {

  private VanillaScale() {}

  public static PieceScale of(
      final Vector3f drawn,
      final float entityScale,
      final Optional<ChildScale> child,
      final BodyPart part) {
    return new PieceScale(drawn.x(), drawn.y())
        .times(entityScale)
        .times(child.map(scale -> scale.of(part)).orElse(1.0F));
  }
}
