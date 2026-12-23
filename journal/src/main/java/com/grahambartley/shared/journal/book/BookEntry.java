package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

record BookEntry(
    Identifier id,
    Identifier category,
    Optional<Identifier> advancement,
    Optional<String> brokenAdvancement,
    boolean secret) {

  static BookEntry read(final Identifier id, final JsonObject json) {
    BookJson.needsText(json, List.of("name", "icon"));
    JsonHelper.getArray(json, "pages");
    final Optional<String> named =
        Optional.ofNullable(JsonHelper.getString(json, "advancement", null));
    final Optional<Identifier> advancement = named.map(Identifier::tryParse);
    return new BookEntry(
        id,
        BookJson.fullId(json, "category"),
        advancement,
        named.filter(name -> advancement.isEmpty()),
        JsonHelper.getBoolean(json, "secret", false));
  }
}
