package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

record BookCategory(Identifier id, Optional<Identifier> parent, boolean secret) {

  static BookCategory read(final Identifier id, final JsonObject json) {
    return new BookCategory(
        id,
        Optional.of(JsonHelper.getString(json, "parent", ""))
            .filter(parent -> !parent.isEmpty())
            .map(Identifier::of),
        JsonHelper.getBoolean(json, "secret", false));
  }
}
