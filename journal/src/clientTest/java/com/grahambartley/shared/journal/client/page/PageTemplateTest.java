package com.grahambartley.shared.journal.client.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PageTemplateTest {

  @Test
  @DisplayName("a page type is one Patchouli custom component that carries its own setting")
  void json() {
    assertEquals(
        JsonParser.parseString(
            """
            {"components": [{
              "type": "patchouli:custom",
              "class": "com.grahambartley.shared.journal.client.page.PlateComponent",
              "image": "#image"
            }]}
            """),
        PageTemplate.json(PlateComponent.class, "image", "#image"));
  }
}
