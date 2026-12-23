package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

record BookCategory(Identifier id, Optional<Identifier> parent, boolean secret) {

  static BookCategory read(final Identifier id, final JsonObject json) {
    BookJson.needsText(json, List.of("name", "description", "icon"));
    return new BookCategory(
        id,
        JsonHelper.getString(json, "parent", "").isEmpty()
            ? Optional.empty()
            : Optional.of(BookJson.fullId(json, "parent")),
        JsonHelper.getBoolean(json, "secret", false));
  }
}
