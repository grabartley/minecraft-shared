package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.migration.Adoptions;
import com.grahambartley.shared.gore.settings.LegacySettings;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

public final class GoreMigration {

  private GoreMigration() {}

  public static AttachmentType<BodyState> adoptBody(
      final Identifier attachmentId, final List<Identifier> modifierIds) {
    final AttachmentType<BodyState> old =
        AttachmentRegistry.create(attachmentId, builder -> builder.persistent(BodyState.CODEC));
    Adoptions.addBody(old, modifierIds);
    return old;
  }

  public static void adoptSettings(
      final String file, final String section, final Map<String, String> keys) {
    Adoptions.addSettings(LegacySettings.of(file, section, keys));
  }

  public static void adoptClientLevel(final String file, final String key) {
    Adoptions.addClientLevel(new Adoptions.LegacyClientLevel(file, key));
  }
}
