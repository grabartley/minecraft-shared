package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RigBodiesTest {

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "grahambartley_gore/rig_body/player_wide.json, geo/entity/player_wide.geo.json",
    "grahambartley_gore/rig_body/player_slim.json, geo/entity/player_slim.geo.json"
  })
  @DisplayName("a rig body file is matched to the rig of the same name")
  void matchesRig(final String file, final String geo) {
    final Identifier rig = RigBodies.geoFor(Identifier.of("grahambartley_gore", file));
    assertEquals(Identifier.of("grahambartley_gore", geo), rig);
    assertTrue(Files.exists(BakedRigs.ENTITY_GEO.getParent().getParent().resolve(geo)));
    assertTrue(
        Files.exists(Path.of("src/client/resources/assets/grahambartley_gore").resolve(file)));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"other_mod:geo/entity/bat.geo.json", "other_mod:geo/entity/missing.geo.json"})
  @DisplayName("a rig with no body file has no parts to lose")
  void unknownRig(final String geo) {
    assertEquals(RigBody.NONE, RigBodies.of(Identifier.of(geo)));
  }
}
