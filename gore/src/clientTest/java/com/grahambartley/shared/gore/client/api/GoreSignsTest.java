package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.client.Translations;
import com.grahambartley.shared.gore.client.hud.LostPartSigns;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoreSignsTest {

  private static final BodyState MAIMED =
      BodyState.WHOLE.cut(BodyPart.LEFT_LEG, 0L, 100).cut(BodyPart.RIGHT_ARM, 10L, 100);

  @Test
  @DisplayName("a whole body that is not bleeding shows no signs")
  void none() {
    assertEquals(List.of(), GoreSigns.of(false, BodyState.WHOLE, (part, text) -> text));
  }

  @Test
  @DisplayName("bleeding comes first, then one sign for each lost part in body order")
  void order() {
    assertEquals(
        List.of(
            new GoreSign(GoreSigns.BLEEDING, Text.translatable(GoreSigns.BLEEDING_TEXT)),
            new GoreSign(
                LostPartSigns.sprite(BodyPart.RIGHT_ARM), LostPartSigns.name(BodyPart.RIGHT_ARM)),
            new GoreSign(
                LostPartSigns.sprite(BodyPart.LEFT_LEG), LostPartSigns.name(BodyPart.LEFT_LEG))),
        GoreSigns.of(true, MAIMED, (part, text) -> text));
  }

  @Test
  @DisplayName("a replaced part shows no sign, since nothing is missing")
  void replaced() {
    assertEquals(
        List.of(), GoreSigns.of(false, BodyState.WHOLE.fit(BodyPart.LEFT_ARM, 0L), (p, t) -> t));
  }

  @Test
  @DisplayName("a mod can add its own text to a lost part's sign")
  void ownText() {
    final Text timed = Text.literal("1:00");
    assertEquals(
        List.of(
            new GoreSign(LostPartSigns.sprite(BodyPart.RIGHT_ARM), timed),
            new GoreSign(
                LostPartSigns.sprite(BodyPart.LEFT_LEG), LostPartSigns.name(BodyPart.LEFT_LEG))),
        GoreSigns.of(false, MAIMED, (part, text) -> part == BodyPart.RIGHT_ARM ? timed : text));
  }

  @Test
  @DisplayName("the bleeding sign ships its icon and its text in every language")
  void bleedingShips() throws IOException {
    assertTrue(
        Files.exists(
            Translations.ASSETS.resolve(
                "textures/gui/sprites/" + GoreSigns.BLEEDING.getPath() + ".png")));
    Translations.assertEverywhere(GoreSigns.BLEEDING_TEXT);
  }
}
