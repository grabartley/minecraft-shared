package com.grahambartley.shared.awareness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.awareness.option.AwarenessConfig;
import com.grahambartley.shared.config.spec.ConfigLangCheck;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import net.minecraft.util.Language;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AwarenessTest {

  private static final Pattern ARGUMENT = Pattern.compile("%(\\d+\\$)?[sd]");
  private static final String ASSETS = "/assets/" + Awareness.MOD_ID + "/";
  private static final List<String> SOUNDS = List.of("notice_tick", "notice_tone", "notice_sting");

  private static Map<String, String> lang(final String language) {
    final Map<String, String> keys = new HashMap<>();
    try (InputStream stream = open("lang/" + language + ".json")) {
      Language.load(stream, keys::put);
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    return keys;
  }

  private static InputStream open(final String path) {
    final InputStream stream = AwarenessTest.class.getResourceAsStream(ASSETS + path);
    assertNotNull(stream, "Missing " + ASSETS + path);
    return stream;
  }

  private static int arguments(final String text) {
    final Matcher matcher = ARGUMENT.matcher(text);
    int count = 0;
    while (matcher.find()) {
      count++;
    }
    return count;
  }

  @Test
  void idsUseTheModuleNamespace() {
    assertEquals("gb_awareness:sync", Awareness.id("sync").toString());
  }

  @Test
  void englishHasEveryOptionKey() {
    assertEquals(List.of(), ConfigLangCheck.missing(AwarenessConfig.SPEC, lang("en_us").keySet()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  void everyLanguageHasEveryKey(final String language) {
    final Map<String, String> english = lang("en_us");
    final Map<String, String> other = lang(language);
    assertEquals(english.keySet(), other.keySet());
    english.forEach((key, text) -> assertEquals(arguments(text), arguments(other.get(key)), key));
  }

  @Test
  void everySoundIsListedWithAFileAndASubtitle() throws IOException {
    final JsonObject sounds;
    try (InputStreamReader reader =
        new InputStreamReader(open("sounds.json"), StandardCharsets.UTF_8)) {
      sounds = JsonParser.parseReader(reader).getAsJsonObject();
    }
    assertEquals(Set.copyOf(SOUNDS), sounds.keySet());
    final Map<String, String> english = lang("en_us");
    for (final String sound : SOUNDS) {
      final JsonObject entry = sounds.getAsJsonObject(sound);
      final String subtitle = entry.get("subtitle").getAsString();
      assertTrue(english.containsKey(subtitle), subtitle);
      assertEquals(
          Awareness.id(sound).toString(), entry.getAsJsonArray("sounds").get(0).getAsString());
      open("sounds/" + sound + ".ogg").close();
    }
  }

  @ParameterizedTest
  @CsvSource({
    "marker_diamond, 9, 12",
    "marker_fill, 9, 12",
    "marker_question, 9, 12",
    "marker_exclamation, 9, 12",
    "chevron_up, 5, 4",
    "chevron_down, 5, 4"
  })
  void spritesHaveTheirDrawnSize(final String sprite, final int width, final int height)
      throws IOException {
    try (InputStream stream = open("textures/gui/sprites/awareness/" + sprite + ".png")) {
      final java.awt.image.BufferedImage image = ImageIO.read(stream);
      assertEquals(width, image.getWidth());
      assertEquals(height, image.getHeight());
    }
  }
}
