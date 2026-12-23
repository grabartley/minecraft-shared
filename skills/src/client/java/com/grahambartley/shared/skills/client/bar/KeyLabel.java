package com.grahambartley.shared.skills.client.bar;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.option.KeyBinding;

public final class KeyLabel {

  private static final int LONGEST = 2;

  private KeyLabel() {}

  public static String of(final KeyBinding key) {
    return key.isUnbound() ? "" : shortened(key.getBoundKeyLocalizedText().getString());
  }

  static String shortened(final String name) {
    final String trimmed = name.trim();
    final String[] words = trimmed.split("\\s+");
    final String label =
        trimmed.length() <= LONGEST || words.length == 1
            ? trimmed
            : Arrays.stream(words).map(KeyLabel::part).collect(Collectors.joining());
    return label.substring(0, Math.min(LONGEST, label.length())).toUpperCase(Locale.ROOT);
  }

  private static String part(final String word) {
    return Character.isDigit(word.charAt(0)) ? word : word.substring(0, 1);
  }
}
