package com.grahambartley.shared.config.text;

import java.util.Arrays;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextContent;
import net.minecraft.text.TranslatableTextContent;

public final class EnglishFallback {

  private final EnglishLines english;

  EnglishFallback(final EnglishLines english) {
    this.english = english;
  }

  public static Text on(final Text text) {
    return Installed.FALLBACK.fill(text);
  }

  Text fill(final Text text) {
    final MutableText filled = MutableText.of(filled(text.getContent())).setStyle(text.getStyle());
    text.getSiblings().forEach(sibling -> filled.append(fill(sibling)));
    return filled;
  }

  private TextContent filled(final TextContent content) {
    if (!(content instanceof TranslatableTextContent line)) {
      return content;
    }
    final String fallback =
        line.getFallback() == null ? english.line(line.getKey()).orElse(null) : line.getFallback();
    return new TranslatableTextContent(
        line.getKey(),
        fallback,
        Arrays.stream(line.getArgs())
            .map(argument -> argument instanceof Text nested ? fill(nested) : argument)
            .toArray());
  }

  private static final class Installed {
    private static final EnglishFallback FALLBACK =
        new EnglishFallback(EnglishLines.ofInstalledMods());
  }
}
