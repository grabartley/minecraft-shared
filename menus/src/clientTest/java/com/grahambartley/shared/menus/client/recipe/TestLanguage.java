package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.MenusModule;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.util.Language;

final class TestLanguage extends Language {

  private final Language game;
  private final Map<String, String> module;

  TestLanguage(final Language game, final String code) {
    this.game = game;
    this.module = load(code);
  }

  private static Map<String, String> load(final String code) {
    final String path = "/assets/" + MenusModule.MOD_ID + "/lang/" + code + ".json";
    final Map<String, String> texts = new HashMap<>();
    try (InputStream stream = MenusModule.class.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing " + path);
      }
      Language.load(stream, texts::put);
    } catch (IOException error) {
      throw new UncheckedIOException(error);
    }
    return texts;
  }

  @Override
  public String get(final String key, final String fallback) {
    return module.getOrDefault(key, game.get(key, fallback));
  }

  @Override
  public boolean hasTranslation(final String key) {
    return module.containsKey(key) || game.hasTranslation(key);
  }

  @Override
  public boolean isRightToLeft() {
    return game.isRightToLeft();
  }

  @Override
  public OrderedText reorder(final StringVisitable text) {
    return game.reorder(text);
  }
}
