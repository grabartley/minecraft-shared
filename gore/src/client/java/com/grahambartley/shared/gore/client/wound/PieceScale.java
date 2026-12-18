package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Optional;
import org.joml.Vector3f;

public record PieceScale(float width, float height) {

  public static final PieceScale ONE = new PieceScale(1.0F, 1.0F);

  public static PieceScale uniform(final float scale) {
    return new PieceScale(scale, scale);
  }

  public static PieceScale vanilla(
      final Vector3f drawn,
      final float entityScale,
      final Optional<ChildScale> child,
      final BodyPart part) {
    return new PieceScale(drawn.x(), drawn.y())
        .times(entityScale)
        .times(child.map(scale -> scale.of(part)).orElse(1.0F));
  }

  public PieceScale times(final float scale) {
    return new PieceScale(width * scale, height * scale);
  }
}
