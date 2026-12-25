package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.Config;
import net.minecraft.text.Text;

public enum WhenEmpty {
  HOLDS_NONE("none"),
  ALLOWS_ALL("all");

  private final String word;

  WhenEmpty(final String word) {
    this.word = word;
  }

  public String word() {
    return word;
  }

  public Text chosen(final int count) {
    return count == 0
        ? Text.translatable(Config.key("list." + word))
        : Text.translatable(Config.key("list.chosen"), count);
  }
}
