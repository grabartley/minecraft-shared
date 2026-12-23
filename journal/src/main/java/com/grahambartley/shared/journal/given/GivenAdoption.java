package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.api.Journal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

record GivenAdoption(AttachmentType<List<String>> type, Map<String, Journal> names) {

  GivenAdoption {
    names = Map.copyOf(names);
  }

  Set<Identifier> books(final List<String> saved) {
    return saved.stream()
        .filter(names::containsKey)
        .map(name -> names.get(name).id())
        .collect(Collectors.toSet());
  }
}
