package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.client.api.ScreenLink;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ScreenLinks {

  private static final Map<DeclaredSpec, List<Link>> LINKS = new ConcurrentHashMap<>();

  private ScreenLinks() {}

  public static void register(
      final DeclaredSpec spec, final String langKey, final ScreenLink opener) {
    final List<Link> links = LINKS.computeIfAbsent(spec, linked -> new CopyOnWriteArrayList<>());
    if (links.stream().anyMatch(link -> link.langKey().equals(langKey))) {
      throw new IllegalArgumentException(
          "Mod '" + spec.modId() + "' already has a screen link called '" + langKey + "'");
    }
    links.add(new Link(langKey, opener));
  }

  static List<Link> of(final DeclaredSpec spec) {
    return List.copyOf(LINKS.getOrDefault(spec, List.of()));
  }

  public static List<String> missingLangKeys(
      final String langKey, final Collection<String> present) {
    return Stream.of(langKey, descriptionKey(langKey), buttonKey(langKey))
        .filter(key -> !present.contains(key))
        .toList();
  }

  private static String descriptionKey(final String langKey) {
    return langKey + ".description";
  }

  private static String buttonKey(final String langKey) {
    return langKey + ".button";
  }

  record Link(String langKey, ScreenLink opener) {

    Text label() {
      return Text.translatable(langKey);
    }

    Text description() {
      return Text.translatable(descriptionKey(langKey));
    }

    Text button() {
      return Text.translatable(buttonKey(langKey));
    }

    Screen open(final Screen parent) {
      return opener.open(parent);
    }
  }
}
