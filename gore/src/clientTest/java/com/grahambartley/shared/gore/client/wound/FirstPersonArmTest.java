package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.LimbModel;
import com.grahambartley.shared.gore.client.api.LimbPass;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FirstPersonArmTest {

  private static final LimbModel FITTED = model("fitted_limb");
  private static final LimbModel GROWN = model("grown_limb");

  private static LimbModel model(final String name) {
    return new LimbModel(
        Identifier.of("test", "geo/entity/" + name + ".geo.json"),
        Identifier.of("test", "textures/entity/" + name + ".png"));
  }

  private static List<LimbPass> limbs(final String fitted, final String bone, final String flesh) {
    return Stream.of(
            LimbPass.of(FITTED, BodyParts.parse(fitted)),
            LimbPass.of(GROWN, BodyParts.parse(bone)),
            new LimbPass(GROWN, "_flesh", BodyParts.parse(flesh)))
        .filter(pass -> !pass.parts().isEmpty())
        .toList();
  }

  private static String name(final LimbPass pass) {
    return pass.model().geo().getPath().replace("geo/entity/", "").replace(".geo.json", "")
        + ":"
        + pass.suffix();
  }

  @ParameterizedTest(name = "fitted [{0}], bone [{1}], flesh [{2}], arm {3} draws {4}")
  @CsvSource({
    "'', '', '', RIGHT_ARM, ''",
    "RIGHT_ARM, '', '', RIGHT_ARM, fitted_limb:",
    "RIGHT_ARM, '', '', LEFT_ARM, ''",
    "'', RIGHT_ARM, '', RIGHT_ARM, grown_limb:",
    "'', RIGHT_ARM LEFT_ARM, LEFT_ARM, LEFT_ARM, grown_limb: grown_limb:_flesh",
    "'', RIGHT_ARM LEFT_ARM, LEFT_ARM, RIGHT_ARM, grown_limb:",
    "'', RIGHT_LEG, LEFT_LEG, RIGHT_ARM, ''",
    "LEFT_ARM, RIGHT_ARM, RIGHT_ARM, LEFT_ARM, fitted_limb:"
  })
  @DisplayName("a first person arm draws every limb pass that covers that arm, in order")
  void passes(
      final String fitted,
      final String bone,
      final String flesh,
      final BodyPart arm,
      final String drawn) {
    final List<String> names =
        FirstPersonArm.passes(limbs(fitted, bone, flesh), arm).stream()
            .map(FirstPersonArmTest::name)
            .toList();

    assertEquals(drawn.isBlank() ? List.of() : List.of(drawn.split(" ")), names);
  }

  @ParameterizedTest(name = "bone [{0}], arm {1}, invisible {2}, scoping {3} shows {4}")
  @CsvSource({
    "RIGHT_ARM, RIGHT_ARM, false, false, true",
    "LEFT_ARM, LEFT_ARM, false, false, true",
    "RIGHT_ARM, RIGHT_ARM, true, false, false",
    "RIGHT_ARM, RIGHT_ARM, false, true, false",
    "RIGHT_ARM, LEFT_ARM, false, false, false",
    "'', RIGHT_ARM, false, false, false",
    "LEFT_ARM RIGHT_LEG, LEFT_ARM, false, false, true"
  })
  @DisplayName(
      "a limb drawn on a lost arm shows in first person on either side, unless the player is"
          + " invisible or looking through a spyglass")
  void showsLimb(
      final String bone,
      final BodyPart arm,
      final boolean invisible,
      final boolean scoping,
      final boolean shown) {
    assertEquals(shown, FirstPersonArm.showsLimb(limbs("", bone, ""), arm, invisible, scoping));
  }
}
