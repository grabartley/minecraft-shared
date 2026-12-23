package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.List;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

final class BookJson {

  private BookJson() {}

  static void needsText(final JsonObject json, final List<String> keys) {
    keys.forEach(key -> JsonHelper.getString(json, key));
  }

  static Identifier fullId(final JsonObject json, final String key) {
    final String named = JsonHelper.getString(json, key);
    if (!named.contains(":")) {
      throw new JsonSyntaxException(
          "\"" + key + "\" is \"" + named + "\", which has no namespace in front of it");
    }
    return Identifier.of(named);
  }
}
