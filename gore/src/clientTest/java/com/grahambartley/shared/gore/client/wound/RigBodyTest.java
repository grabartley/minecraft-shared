package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RigBodyTest {

  private static final RigBody BODY =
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
          List.of("armor_body"));

  @ParameterizedTest(name = "{0} is owned by {1}")
  @CsvSource({
    "right_arm_stump, RIGHT_ARM",
    "head_cut, HEAD",
    "right_arm, RIGHT_ARM",
    "body, ''",
    "armor_body, ''",
    "right_arm_cut_end, ''"
  })
  @DisplayName("a bone belongs to the part that names it")
  void owner(final String bone, final String part) {
    assertEquals(
        part.isEmpty() ? Optional.empty() : Optional.of(BodyPart.valueOf(part)),
        BODY.owner(bone).map(Map.Entry::getKey));
  }
}
