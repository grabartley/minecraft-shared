package com.grahambartley.shared.gore.migration;

import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.settings.LegacySettings;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

public final class Adoptions {

  public record LegacyClientLevel(String file, String key) {}

  private static final List<AttachmentType<BodyState>> BODIES = new ArrayList<>();
  private static final Set<Identifier> MODIFIERS = new LinkedHashSet<>();
  private static final List<LegacySettings> SETTINGS = new ArrayList<>();
  private static final List<LegacyClientLevel> CLIENT_LEVELS = new ArrayList<>();

  private Adoptions() {}

  public static synchronized void addBody(
      final AttachmentType<BodyState> body, final List<Identifier> modifierIds) {
    BODIES.add(body);
    MODIFIERS.addAll(modifierIds);
  }

  public static synchronized void addSettings(final LegacySettings settings) {
    SETTINGS.add(settings);
  }

  public static synchronized void addClientLevel(final LegacyClientLevel level) {
    CLIENT_LEVELS.add(level);
  }

  public static synchronized List<AttachmentType<BodyState>> legacyBodies() {
    return List.copyOf(BODIES);
  }

  public static synchronized List<Identifier> legacyModifiers() {
    return List.copyOf(MODIFIERS);
  }

  public static synchronized List<LegacySettings> legacySettings() {
    return List.copyOf(SETTINGS);
  }

  public static synchronized List<LegacyClientLevel> legacyClientLevels() {
    return List.copyOf(CLIENT_LEVELS);
  }
}
