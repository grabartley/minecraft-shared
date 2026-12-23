package com.grahambartley.shared.journal.client.page;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.util.Identifier;
import vazkii.patchouli.api.ICustomComponent;
import vazkii.patchouli.api.PatchouliAPI;

final class PageTemplate {

  private PageTemplate() {}

  static void register(
      final Identifier type,
      final Class<? extends ICustomComponent> component,
      final String field,
      final String value) {
    final byte[] json = json(component, field, value).toString().getBytes(StandardCharsets.UTF_8);
    PatchouliAPI.get().registerTemplateAsBuiltin(type, () -> new ByteArrayInputStream(json));
  }

  static JsonObject json(
      final Class<? extends ICustomComponent> component, final String field, final String value) {
    final JsonObject drawn = new JsonObject();
    drawn.addProperty("type", "patchouli:custom");
    drawn.addProperty("class", component.getName());
    drawn.addProperty(field, value);
    final JsonArray components = new JsonArray();
    components.add(drawn);
    final JsonObject template = new JsonObject();
    template.add("components", components);
    return template;
  }
}
