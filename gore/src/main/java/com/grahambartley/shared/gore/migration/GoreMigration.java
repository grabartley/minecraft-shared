package com.grahambartley.shared.gore.migration;

import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.settings.LegacySettings;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

public final class GoreMigration {

  public record LegacyClientLevel(String file, String key) {}

  private static final List<AttachmentType<BodyState>> BODIES = new ArrayList<>();
  private static final Set<Identifier> MODIFIERS = new LinkedHashSet<>();
  private static final List<LegacySettings> SETTINGS = new ArrayList<>();
  private static final List<LegacyClientLevel> CLIENT_LEVELS = new ArrayList<>();

  private GoreMigration() {}

  public static synchronized AttachmentType<BodyState> adoptBody(
      final Identifier attachmentId, final List<Identifier> modifierIds) {
    final AttachmentType<BodyState> old =
        AttachmentRegistry.create(attachmentId, builder -> builder.persistent(BodyState.CODEC));
    BODIES.add(old);
    MODIFIERS.addAll(modifierIds);
    return old;
  }

  public static synchronized void adoptSettings(
      final String file, final String section, final Map<String, String> keys) {
    SETTINGS.add(LegacySettings.of(file, section, keys));
  }

  public static synchronized void adoptClientLevel(final String file, final String key) {
    CLIENT_LEVELS.add(new LegacyClientLevel(file, key));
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
