package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlayerRigTest {

  @ParameterizedTest(name = "slim {0}: {1}")
  @CsvSource({"false, player_wide", "true, player_slim"})
  @DisplayName("each player arm width has its own shipped rig with a body file")
  void ships(final boolean slim, final String name) {
    final Identifier geo = PlayerRig.geo(slim);
    assertEquals(Identifier.of("grahambartley_gore", "geo/entity/" + name + ".geo.json"), geo);
    assertTrue(Files.exists(BakedRigs.ENTITY_GEO.resolve(name + ".geo.json")), geo.toString());
    assertTrue(Files.exists(BakedRigs.RIG_BODIES.resolve(name + ".json")), name);
  }
}
