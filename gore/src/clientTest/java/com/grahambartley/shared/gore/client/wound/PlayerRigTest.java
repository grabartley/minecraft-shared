package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlayerRigTest {

  @ParameterizedTest(name = "slim {0}: {1}")
  @CsvSource({"false, player_wide", "true, player_slim"})
  @DisplayName("each player arm width has its own rig")
  void followsTheArmWidth(final boolean slim, final String name) {
    assertEquals(Identifier.of("gb_gore", "geo/entity/" + name + ".geo.json"), PlayerRig.geo(slim));
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource({"WIDE, player_wide", "SLIM, player_slim"})
  @DisplayName("a player's rig follows the arm width of their skin")
  void followsTheSkin(final SkinTextures.Model model, final String name) {
    final SkinTextures skin =
        new SkinTextures(Identifier.of("test", "skin"), null, null, null, model, true);
    assertEquals(Identifier.of("gb_gore", "geo/entity/" + name + ".geo.json"), PlayerRig.geo(skin));
  }
}
