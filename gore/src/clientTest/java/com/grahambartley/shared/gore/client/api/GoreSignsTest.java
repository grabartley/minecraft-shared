package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.client.Translations;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
            lost(BodyPart.RIGHT_ARM),
            lost(BodyPart.LEFT_LEG)),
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
        List.of(new GoreSign(lost(BodyPart.RIGHT_ARM).sprite(), timed), lost(BodyPart.LEFT_LEG)),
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

  private static GoreSign lost(final BodyPart part) {
    return new GoreSign(
        Identifier.of("gb_gore", "hud/lost_" + part.asString()),
        Text.translatable("gb_gore.lost_part.sign." + part.asString()));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "RIGHT_ARM, hud/lost_right_arm, gb_gore.lost_part.sign.right_arm",
    "LEFT_ARM, hud/lost_left_arm, gb_gore.lost_part.sign.left_arm",
    "RIGHT_LEG, hud/lost_right_leg, gb_gore.lost_part.sign.right_leg",
    "LEFT_LEG, hud/lost_left_leg, gb_gore.lost_part.sign.left_leg",
    "HEAD, hud/lost_head, gb_gore.lost_part.sign.head"
  })
  @DisplayName("each lost part has its own shipped icon and a sign that names it in every language")
  void lostPartSign(final BodyPart part, final String sprite, final String key) throws IOException {
    assertEquals(
        List.of(new GoreSign(Identifier.of("gb_gore", sprite), Text.translatable(key))),
        GoreSigns.of(false, BodyState.WHOLE.cut(part, 0L, 100), (lost, text) -> text));
    assertTrue(
        Files.exists(Translations.ASSETS.resolve("textures/gui/sprites/" + sprite + ".png")),
        sprite);
    Translations.assertEverywhere(key);
  }
}
