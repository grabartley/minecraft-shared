package com.grahambartley.shared.testserver.config;

import java.util.List;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Language;

final class ClientWithoutMods {

  private ClientWithoutMods() {}

  static List<String> read(final List<Text> texts) {
    final Language installed = Language.getInstance();
    Language.setInstance(new NoLines(installed));
    try {
      return texts.stream().map(Text::getString).toList();
    } finally {
      Language.setInstance(installed);
    }
  }

  private static final class NoLines extends Language {

    private final Language installed;

    private NoLines(final Language installed) {
      this.installed = installed;
    }

    @Override
    public String get(final String key, final String fallback) {
      return fallback;
    }

    @Override
    public boolean hasTranslation(final String key) {
      return false;
    }

    @Override
    public boolean isRightToLeft() {
      return installed.isRightToLeft();
    }

    @Override
    public OrderedText reorder(final StringVisitable text) {
      return installed.reorder(text);
    }
  }
}
