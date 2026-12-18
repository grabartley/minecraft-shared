package com.grahambartley.shared.gore.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.Translations;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LostPartSignsTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "RIGHT_ARM, hud/lost_right_arm",
    "LEFT_ARM, hud/lost_left_arm",
    "RIGHT_LEG, hud/lost_right_leg",
    "LEFT_LEG, hud/lost_left_leg",
    "HEAD, hud/lost_head"
  })
  @DisplayName("each lost part has its own shipped icon and a sign in every language")
  void lostPartSign(final BodyPart part, final String sprite) throws IOException {
    assertEquals("grahambartley_gore", LostPartSigns.sprite(part).getNamespace());
    assertEquals(sprite, LostPartSigns.sprite(part).getPath());
    assertTrue(
        Files.exists(Translations.ASSETS.resolve("textures/gui/sprites/" + sprite + ".png")),
        sprite);
    Translations.assertEverywhere(LostPartSigns.SIGN + part.asString());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"RIGHT_ARM", "LEFT_LEG"})
  @DisplayName("a lost part's sign names the part")
  void name(final BodyPart part) {
    assertEquals(Text.translatable(LostPartSigns.SIGN + part.asString()), LostPartSigns.name(part));
  }
}
