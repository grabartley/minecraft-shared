package com.grahambartley.shared.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

final class TextKeys {

  private TextKeys() {}

  static List<String> of(List<Text> texts) {
    List<String> keys = new ArrayList<>();
    texts.forEach(text -> collect(text, keys));
    return List.copyOf(keys);
  }

  private static void collect(Text text, List<String> keys) {
    if (text.getContent() instanceof TranslatableTextContent translatable) {
      keys.add(translatable.getKey());
      for (Object arg : translatable.getArgs()) {
        if (arg instanceof Text nested) {
          collect(nested, keys);
        }
      }
    }
    text.getSiblings().forEach(sibling -> collect(sibling, keys));
  }
}
