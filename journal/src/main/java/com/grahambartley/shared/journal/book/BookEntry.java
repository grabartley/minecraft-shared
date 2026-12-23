package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

record BookEntry(
    Identifier id, Identifier category, Optional<Identifier> advancement, boolean secret) {

  static BookEntry read(final Identifier id, final JsonObject json) {
    BookJson.needsText(json, List.of("name", "icon"));
    JsonHelper.getArray(json, "pages");
    return new BookEntry(
        id,
        BookJson.fullId(json, "category"),
        Optional.ofNullable(JsonHelper.getString(json, "advancement", null)).map(Identifier::of),
        JsonHelper.getBoolean(json, "secret", false));
  }
}
