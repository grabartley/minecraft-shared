package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.client.api.PieceFate;
import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SeveredPiecesTest {

  @ParameterizedTest(name = "seen before {0}, cut at {1}, now {2}: {3}")
  @CsvSource({
    "true, 100, 101, true",
    "true, 100, 5000, true",
    "false, 100, 105, true",
    "false, 100, 110, true",
    "false, 100, 111, false",
    "false, 100, 9000, false"
  })
  @DisplayName("a part counts as newly cut once: when it goes, or when a body arrives just cut")
  void fresh(final boolean seen, final long cutAt, final long now, final boolean isNew) {
    final BodyState after = BodyState.WHOLE.cut(BodyPart.RIGHT_LEG, cutAt, 0);
    assertEquals(
        isNew ? List.of(BodyPart.RIGHT_LEG) : List.of(),
        SeveredPieces.newCuts(seen ? BodyState.WHOLE : null, after, now));
  }

  @ParameterizedTest(name = "{0} already gone")
  @CsvSource({"HEAD", "LEFT_ARM"})
  @DisplayName("a part already gone last time is not new, but a second cut is")
  void secondCut(final BodyPart gone) {
    final BodyState before = BodyState.WHOLE.cut(gone, 0L, 0);
    final BodyState after = before.cut(BodyPart.RIGHT_ARM, 500L, 0);
    assertEquals(List.of(BodyPart.RIGHT_ARM), SeveredPieces.newCuts(before, after, 500L));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"RIGHT_ARM", "LEFT_LEG"})
  @DisplayName("a replaced limb cut off is not a new cut, since nothing of the body flies")
  void replacedCut(final BodyPart part) {
    final BodyState before = BodyState.WHOLE.fit(part, 0L);
    assertEquals(List.of(), SeveredPieces.newCuts(before, before.cut(part, 500L, 0), 500L));
  }

  @ParameterizedTest(name = "look {0}, invisible {1}, hidden {2}, fate {3}: {4}")
  @CsvSource({
    "true, false, false, FADES, true",
    "true, false, false, CRUMBLES, true",
    "true, false, false, NONE, false",
    "false, false, false, FADES, false",
    "true, true, false, FADES, false",
    "true, false, true, FADES, false"
  })
  @DisplayName(
      "a piece is thrown only from a body that is drawn, never on gore Off or with a fate of NONE")
  void thrown(
      final boolean look,
      final boolean invisible,
      final boolean hidden,
      final PieceFate fate,
      final boolean expected) {
    assertEquals(expected, SeveredPieces.thrown(look, invisible, hidden, fate));
  }

  @ParameterizedTest(name = "blow {0}, outward ({1}, {2}) -> ({3}, {4})")
  @CsvSource({
    "0, -1, 0, 0.18, 0",
    "90, -1, 0, 0, 0.18",
    "180, 0, 1, -0.18, 0",
    "NaN, -1, 0, -0.18, 0",
    "NaN, 0, 3, 0, 0.18",
    "NaN, 0, 0, 0, 0"
  })
  @DisplayName(
      "a piece flies the way the blow went, else straight out from the wound, and"
          + " always a little up")
  void velocity(
      final float yaw, final double outX, final double outZ, final double x, final double z) {
    final Vec3d thrown =
        SeveredPieces.velocity(yaw, new Vec3d(outX, 0.5, outZ), new Vec3d(0.0, 0.0, 0.0));
    assertEquals(x, thrown.x, 1.0e-6);
    assertEquals(SeveredPieces.LIFT, thrown.y, 1.0e-6);
    assertEquals(z, thrown.z, 1.0e-6);
  }

  @ParameterizedTest(name = "body moving ({0}, {1}, {2})")
  @CsvSource({"0.2, 0, 0", "0, -0.1, 0.3"})
  @DisplayName("a piece keeps the speed of the body it came from")
  void carries(final double x, final double y, final double z) {
    final Vec3d still = SeveredPieces.velocity(0.0F, Vec3d.ZERO, Vec3d.ZERO);
    final Vec3d moving = SeveredPieces.velocity(0.0F, Vec3d.ZERO, new Vec3d(x, y, z));
    assertEquals(new Vec3d(x, y, z).distanceTo(moving.subtract(still)), 0.0, 1.0e-9);
  }

  @ParameterizedTest(name = "over {0}, y {1}, in fluid {2}: gone {3}")
  @CsvSource({
    "false, 64, false, false",
    "true, 64, false, true",
    "false, 64, true, true",
    "false, -127, false, false",
    "false, -129, false, true"
  })
  @DisplayName(
      "a piece goes when its time is up, when it sinks into liquid or falls out of" + " the world")
  void gone(final boolean over, final double y, final boolean fluid, final boolean expected) {
    final PieceLife life =
        over ? PieceLife.at(5000, PieceFate.FADES) : PieceLife.at(0, PieceFate.FADES);
    assertEquals(expected, SeveredPieces.gone(life, y, -64, fluid));
  }

  @ParameterizedTest(name = "floor {0}, half depth {1}, scale {2}: {3}")
  @CsvSource({"64, 0.125, 0.9375, 64.1171875", "10.5, 0.25, 1.0, 10.75"})
  @DisplayName("a lying piece rests with its side on the floor, not sunk into it")
  void rest(final double floor, final float halfDepth, final float scale, final double rest) {
    assertEquals(rest, SeveredPieces.rest(floor, halfDepth, scale), 1.0e-9);
  }
}
