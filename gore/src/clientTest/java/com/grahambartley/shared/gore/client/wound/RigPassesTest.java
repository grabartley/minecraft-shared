package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RigPassesTest {

  static final RigBody BODY =
      new RigBody(
          Map.of(
              BodyPart.HEAD,
              new RigPart(
                  "head", Optional.empty(), "head_wound", "head_cut", Optional.empty(), List.of()),
              BodyPart.RIGHT_ARM,
              new RigPart(
                  "right_arm",
                  Optional.of("right_arm_stump"),
                  "right_arm_wound",
                  "right_arm_cut",
                  Optional.empty(),
                  List.of())),
          List.of());

  @ParameterizedTest(name = "lost [{0}], replaced [{1}], bone {2}: {3}")
  @CsvSource({
    "'', '', body, ALL",
    "'', '', right_arm, ALL",
    "'', '', right_arm_stump, SKIP",
    "'', '', right_arm_wound, SKIP",
    "'', '', right_arm_cut, SKIP",
    "'', '', head_cut, SKIP",
    "RIGHT_ARM, '', right_arm, SKIP",
    "RIGHT_ARM, '', right_arm_stump, ALL",
    "RIGHT_ARM, '', right_arm_wound, SKIP",
    "RIGHT_ARM, '', right_arm_cut, SKIP",
    "RIGHT_ARM, '', head, ALL",
    "HEAD, '', head, SKIP",
    "HEAD, '', head_wound, SKIP",
    "HEAD RIGHT_ARM, '', armor_body, ALL",
    "'', RIGHT_ARM, right_arm, CHILDREN",
    "'', RIGHT_ARM, right_arm_stump, SKIP",
    "'', RIGHT_ARM, right_arm_wound, SKIP",
    "'', RIGHT_ARM, head, ALL"
  })
  @DisplayName(
      "the body pass hides lost parts and every wound piece, shows a lost part's stump, and"
          + " keeps only the children of a replaced part")
  void body(
      final String lost, final String replaced, final String bone, final RigPasses.Draw expected) {
    assertEquals(
        expected, RigPasses.body(BODY, BodyParts.parse(lost), BodyParts.parse(replaced), bone));
  }

  @ParameterizedTest(name = "drawing [{0}], bone {1}: {2}")
  @CsvSource({
    "RIGHT_ARM, right_arm, ALL",
    "RIGHT_ARM, right_arm_stump, SKIP",
    "RIGHT_ARM, right_arm_wound, SKIP",
    "RIGHT_ARM, right_arm_cut, SKIP",
    "RIGHT_ARM, head, CHILDREN",
    "RIGHT_ARM, body, CHILDREN",
    "RIGHT_ARM, item_right, CHILDREN",
    "'', right_arm, CHILDREN"
  })
  @DisplayName("a limb pass draws only the bones of the parts it was given")
  void limb(final String drawn, final String bone, final RigPasses.Draw expected) {
    assertEquals(expected, RigPasses.limb(BODY, BodyParts.parse(drawn), bone));
  }

  @ParameterizedTest(name = "drawing [{0}], bone {1}: {2}")
  @CsvSource({
    "RIGHT_ARM, right_arm_wound, ALL",
    "RIGHT_ARM, right_arm, SKIP",
    "RIGHT_ARM, right_arm_stump, SKIP",
    "RIGHT_ARM, head_wound, SKIP",
    "RIGHT_ARM, head, CHILDREN",
    "RIGHT_ARM, body, CHILDREN",
    "RIGHT_ARM, root, CHILDREN",
    "HEAD, head_wound, ALL",
    "HEAD, head_cut, SKIP",
    "'', right_arm_wound, SKIP"
  })
  @DisplayName("the wound pass draws only the wound pieces of the parts it was given")
  void wound(final String drawn, final String bone, final RigPasses.Draw expected) {
    assertEquals(expected, RigPasses.wound(BODY, BodyParts.parse(drawn), bone));
  }

  @ParameterizedTest(name = "lost [{0}], replaced [{1}], bone {2}: {3}")
  @CsvSource({
    "'', '', right_shin, ALL",
    "RIGHT_LEG, '', right_shin, SKIP",
    "'', RIGHT_LEG, right_shin, CHILDREN",
    "'', RIGHT_LEG, right_leg, CHILDREN"
  })
  @DisplayName("a limb's lower joint is drawn, lost and replaced together with the limb")
  void joints(
      final String lost, final String replaced, final String bone, final RigPasses.Draw expected) {
    final RigBody bending =
        new RigBody(
            Map.of(
                BodyPart.RIGHT_LEG,
                new RigPart(
                    "right_leg",
                    Optional.of("right_leg_stump"),
                    "right_leg_wound",
                    "right_leg_cut",
                    Optional.empty(),
                    List.of("right_shin"))),
            List.of());
    assertEquals(
        expected, RigPasses.body(bending, BodyParts.parse(lost), BodyParts.parse(replaced), bone));
    assertEquals(
        RigPasses.Draw.SKIP, RigPasses.limb(bending, BodyParts.parse(replaced), "right_shin"));
    assertEquals(
        RigPasses.Draw.SKIP, RigPasses.wound(bending, BodyParts.parse(lost), "right_shin"));
  }

  @ParameterizedTest(name = "{0}: cubes {1}, children {2}")
  @CsvSource({"SKIP, false, false", "CHILDREN, false, true", "ALL, true, true"})
  @DisplayName("each draw choice says whether a bone's cubes and its children are drawn")
  void draws(final RigPasses.Draw draw, final boolean cubes, final boolean descends) {
    assertEquals(cubes, draw.cubes());
    assertEquals(descends, draw.descends());
  }
}
