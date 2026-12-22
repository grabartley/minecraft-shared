package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.Guns;
import com.ibm.icu.text.PluralRules;
import com.ibm.icu.util.ULocale;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CountedName {

  private static final Logger LOGGER = LoggerFactory.getLogger(Guns.MOD_ID);

  static final int ENDLESS = 100;

  record Keys(String language, Set<String> translated) {}

  private static Keys selected = new Keys(Language.DEFAULT_LANGUAGE, Set.of());
  private static Keys fallback = selected;

  private CountedName() {}

  static void register() {
    ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
        .registerReloadListener(
            new SimpleSynchronousResourceReloadListener() {
              @Override
              public Identifier getFabricId() {
                return Guns.id("counted_names");
              }

              @Override
              public void reload(final ResourceManager manager) {
                selected =
                    read(manager, MinecraftClient.getInstance().getLanguageManager().getLanguage());
                fallback = read(manager, Language.DEFAULT_LANGUAGE);
              }
            });
  }

  private static Keys read(final ResourceManager manager, final String language) {
    final Set<String> translated = new HashSet<>();
    for (final String namespace : manager.getAllNamespaces()) {
      for (final Resource file :
          manager.getAllResources(Identifier.of(namespace, "lang/" + language + ".json"))) {
        try (InputStream in = file.getInputStream()) {
          Language.load(in, (key, value) -> translated.add(key));
        } catch (final IOException | RuntimeException unreadable) {
          LOGGER.warn("Could not read {} plurals from {}", language, file.getPackId(), unreadable);
        }
      }
    }
    return new Keys(language, translated);
  }

  static Text of(final Text name, final int count) {
    if (!(name.getContent() instanceof TranslatableTextContent translated)) {
      return name;
    }
    return Text.translatable(
            key(translated.getKey(), count, selected, fallback), translated.getArgs())
        .setStyle(name.getStyle());
  }

  static String key(final String name, final int count, final Keys selected, final Keys fallback) {
    final Keys named = selected.translated().contains(name) ? selected : fallback;
    final String form = PluralRules.forLocale(new ULocale(named.language())).select(count);
    final String exact = name + "." + form;
    if (named.translated().contains(exact)) {
      return exact;
    }
    final String other = name + "." + PluralRules.KEYWORD_OTHER;
    return !form.equals(PluralRules.KEYWORD_ONE) && named.translated().contains(other)
        ? other
        : name;
  }
}
