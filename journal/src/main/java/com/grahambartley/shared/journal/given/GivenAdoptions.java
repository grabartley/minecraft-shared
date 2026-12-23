package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.api.Journal;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.minecraft.util.Identifier;

public final class GivenAdoptions {

  private static final List<GivenAdoption> ADOPTIONS = new CopyOnWriteArrayList<>();

  private GivenAdoptions() {}

  public static void add(final Identifier attachmentId, final Map<String, Journal> names) {
    ADOPTIONS.add(
        new GivenAdoption(
            AttachmentRegistry.create(
                attachmentId, builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath()),
            names));
  }

  static List<GivenAdoption> all() {
    return List.copyOf(ADOPTIONS);
  }
}
