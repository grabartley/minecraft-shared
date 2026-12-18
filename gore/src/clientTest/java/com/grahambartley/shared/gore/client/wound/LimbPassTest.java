package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbPassTest {

  @ParameterizedTest(name = "{0}, rig names [{1}], suffix [{2}]: {3}")
  @CsvSource({
    "RIGHT_ARM, '', '', right_arm",
    "RIGHT_ARM, right_arm_slim, '', right_arm_slim",
    "RIGHT_ARM, right_arm_slim, _flesh, right_arm_slim_flesh",
    "HEAD, '', _flesh, head_flesh",
    "LEFT_LEG, '', '', left_leg"
  })
  @DisplayName("a pass draws the piece the rig names for the part, with the pass's own suffix")
  void boneName(
      final BodyPart part, final String named, final String suffix, final String expected) {
    final RigPart rig =
        new RigPart(
            "bone",
            Optional.empty(),
            "wound",
            "cut",
            named.isEmpty() ? Optional.empty() : Optional.of(named),
            List.of());
    assertEquals(
        expected,
        new LimbPass(
                new LimbModel(
                    Identifier.of("test", "geo/entity/limb.geo.json"),
                    Identifier.of("test", "textures/entity/limb.png")),
                suffix,
                Set.of(part))
            .boneName(rig, part));
  }
}
