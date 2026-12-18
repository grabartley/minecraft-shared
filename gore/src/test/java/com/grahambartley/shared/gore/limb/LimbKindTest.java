package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbKindTest {

  @ParameterizedTest(name = "{0}, {1}-handed: {2} then {3}")
  @CsvSource({
    "ARM, RIGHT, RIGHT_ARM, LEFT_ARM",
    "ARM, LEFT, LEFT_ARM, RIGHT_ARM",
    "LEG, RIGHT, RIGHT_LEG, LEFT_LEG",
    "LEG, LEFT, LEFT_LEG, RIGHT_LEG"
  })
  @DisplayName("a kind lists the natural side first, then the other")
  void parts(final LimbKind kind, final Arm natural, final BodyPart first, final BodyPart second) {
    assertEquals(List.of(first, second), kind.parts(natural));
  }

  @ParameterizedTest(name = "{0} is {1}")
  @CsvSource({"RIGHT_ARM, ARM", "LEFT_ARM, ARM", "RIGHT_LEG, LEG", "LEFT_LEG, LEG", "HEAD, ''"})
  @DisplayName("every limb has a kind and the head has none")
  void of(final BodyPart part, final String kind) {
    assertEquals(
        kind.isEmpty() ? Optional.empty() : Optional.of(LimbKind.valueOf(kind)), LimbKind.of(part));
  }

  @ParameterizedTest(name = "{0}-handed: {1}")
  @CsvSource({
    "RIGHT, RIGHT_ARM LEFT_ARM RIGHT_LEG LEFT_LEG",
    "LEFT, LEFT_ARM RIGHT_ARM LEFT_LEG RIGHT_LEG"
  })
  @DisplayName("every limb in order: the arms first, then the legs, the natural side first")
  void limbs(final Arm natural, final String order) {
    assertEquals(
        Arrays.stream(order.split(" ")).map(BodyPart::valueOf).toList(), LimbKind.limbs(natural));
  }
}
