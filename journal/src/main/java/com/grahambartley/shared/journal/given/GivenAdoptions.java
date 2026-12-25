package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.api.Journal;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

public final class GivenAdoptions {

  private static final List<Adoption> ADOPTIONS = new CopyOnWriteArrayList<>();

  private GivenAdoptions() {}

  public static void add(final Identifier attachmentId, final Map<String, Journal> names) {
    ADOPTIONS.add(
        new Adoption(
            AttachmentRegistry.create(
                attachmentId, builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath()),
            names));
  }

  static List<Adoption> all() {
    return List.copyOf(ADOPTIONS);
  }

  record Adoption(AttachmentType<List<String>> type, Map<String, Journal> names) {

    Adoption {
      names = Map.copyOf(names);
    }

    Set<Identifier> books(final List<String> saved) {
      return saved.stream()
          .filter(names::containsKey)
          .map(name -> names.get(name).id())
          .collect(Collectors.toSet());
    }
  }
}
