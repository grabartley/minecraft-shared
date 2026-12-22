package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.gore.client.api.PieceFate;
import com.grahambartley.shared.gore.client.api.PieceScale;
import com.grahambartley.shared.gore.client.api.WoundLook;
import java.util.OptionalDouble;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SeveredPieceTest {

  private static final class StillPiece implements PieceModel {

    @Override
    public PieceShape shape() {
      return new PieceShape(new Vector3f(), 0.125F);
    }

    @Override
    public PieceScale scale() {
      return PieceScale.ONE;
    }

    @Override
    public void draw(
        final MatrixStack stack,
        final VertexConsumerProvider consumers,
        final WoundLook look,
        final int light,
        final int colour) {}
  }

  @ParameterizedTest(name = "{0} ticks, {1}")
  @CsvSource({"1, FADES", "30, FADES", "65, CRUMBLES"})
  @DisplayName("a piece ages one tick per step and remembers where it was for smooth drawing")
  void advances(final int ticks, final PieceFate fate) {
    final PieceFlight start =
        PieceFlight.thrown(new Vec3d(0.0, 70.0, 0.0), new Vec3d(0.1, 0.1, 0.0), 5.0F, 5.0F);
    final SeveredPiece piece =
        new SeveredPiece(new StillPiece(), WoundLooks.FRESH, fate, 0.0F, start);
    PieceFlight previous = start;
    for (int i = 0; i < ticks; i++) {
      previous = piece.flight();
      piece.advance(piece.flight().step(OptionalDouble.empty(), false, false, false));
    }
    assertEquals(ticks, piece.age());
    assertSame(previous, piece.last());
    assertEquals(PieceLife.at(ticks, fate), piece.life());
  }
}
