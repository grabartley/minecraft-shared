package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.JournalModule;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class GivenAttachment {

  public static final AttachmentType<GivenJournals> TYPE =
      AttachmentRegistry.create(
          JournalModule.id("given"),
          builder -> builder.persistent(GivenJournals.CODEC).copyOnDeath());

  private GivenAttachment() {}

  public static void register() {}

  public static GivenJournals get(final AttachmentTarget player) {
    adopt(player, GivenAdoptions.all());
    return player.getAttachedOrElse(TYPE, GivenJournals.NONE);
  }

  public static void set(final AttachmentTarget player, final GivenJournals given) {
    player.setAttached(TYPE, given.books().isEmpty() ? null : given);
  }

  static void adopt(final AttachmentTarget player, final List<GivenAdoptions.Adoption> adoptions) {
    for (final GivenAdoptions.Adoption adoption : adoptions) {
      final List<String> names = player.removeAttached(adoption.type());
      if (names != null) {
        set(
            player,
            player.getAttachedOrElse(TYPE, GivenJournals.NONE).withAll(adoption.books(names)));
      }
    }
  }
}
