package com.grahambartley.shared.guns.client;

import com.ibm.icu.text.PluralRules;
import com.ibm.icu.util.ULocale;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

final class CountedName {

  static final int ENDLESS = 100;

  private CountedName() {}

  static Text of(final Text name, final int count) {
    if (!(name.getContent() instanceof TranslatableTextContent translated)) {
      return name;
    }
    final String key =
        key(
            translated.getKey(),
            count,
            MinecraftClient.getInstance().getLanguageManager().getLanguage(),
            I18n::hasTranslation);
    return Text.translatable(key, translated.getArgs()).setStyle(name.getStyle());
  }

  static String key(
      final String name,
      final int count,
      final String language,
      final Predicate<String> translated) {
    final String form = PluralRules.forLocale(new ULocale(language)).select(count);
    final String exact = name + "." + form;
    if (translated.test(exact)) {
      return exact;
    }
    final String other = name + "." + PluralRules.KEYWORD_OTHER;
    return !form.equals(PluralRules.KEYWORD_ONE) && translated.test(other) ? other : name;
  }
}
