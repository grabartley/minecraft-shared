package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RigPartTest {

  @ParameterizedTest(name = "stump {0}, bone {1}: {2}")
  @CsvSource({
    "true, left_leg, true",
    "true, left_leg_stump, true",
    "true, left_leg_wound, true",
    "true, left_leg_cut, true",
    "true, left_leg_cut_end, false",
    "true, armor_left_leg, false",
    "false, left_leg_stump, false"
  })
  @DisplayName("a part names its own bone, stump, wound and cut and nothing else")
  void names(final boolean stump, final String bone, final boolean expected) {
    final RigPart part =
        new RigPart(
            "left_leg",
            stump ? Optional.of("left_leg_stump") : Optional.empty(),
            "left_leg_wound",
            "left_leg_cut",
            Optional.empty(),
            List.of());
    assertEquals(expected, part.names(bone));
  }

  @ParameterizedTest(name = "bone {0}, inside the cut {1}: {2}")
  @CsvSource({
    "left_leg_cut, false, true",
    "left_leg_cut_end, true, true",
    "left_leg, false, false",
    "armor_left_leg, false, false"
  })
  @DisplayName("the cut bone and everything inside it make up the cut end of a severed piece")
  void cutEnd(final String bone, final boolean inside, final boolean expected) {
    final RigPart part =
        new RigPart(
            "left_leg",
            Optional.empty(),
            "left_leg_wound",
            "left_leg_cut",
            Optional.empty(),
            List.of());
    assertEquals(expected, part.cutEnd(bone, inside));
  }

  @ParameterizedTest(name = "{0}, limb bone {1}: {2}")
  @CsvSource({
    "RIGHT_ARM, '', right_arm",
    "LEFT_LEG, '', left_leg",
    "RIGHT_ARM, right_arm_slim, right_arm_slim"
  })
  @DisplayName("a part wears the limb bone named after it unless the rig names another")
  void limbBone(final BodyPart part, final String named, final String expected) {
    final RigPart rig =
        new RigPart(
            "bone",
            Optional.empty(),
            "wound",
            "cut",
            named.isEmpty() ? Optional.empty() : Optional.of(named),
            List.of());
    assertEquals(expected, rig.limbBone(part));
  }

  @ParameterizedTest(name = "bone {0}: {1}")
  @CsvSource({"left_shin, true", "right_shin, false", "left_leg, true"})
  @DisplayName("a part names the joints below its own bone")
  void joints(final String bone, final boolean expected) {
    final RigPart part =
        new RigPart(
            "left_leg",
            Optional.empty(),
            "left_leg_wound",
            "left_leg_cut",
            Optional.empty(),
            List.of("left_shin"));
    assertEquals(expected, part.names(bone));
  }
}
