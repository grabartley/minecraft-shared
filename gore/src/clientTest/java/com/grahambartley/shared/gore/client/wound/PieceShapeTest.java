package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceShapeTest {

  private static float[] jsonBounds(final String rig, final String part) throws IOException {
    final JsonArray bones =
        JsonParser.parseString(Files.readString(BakedRigs.ENTITY_GEO.resolve(rig + ".geo.json")))
            .getAsJsonObject()
            .getAsJsonArray("minecraft:geometry")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("bones");
    final Map<String, String> parents = new HashMap<>();
    for (final JsonElement bone : bones) {
      final JsonObject object = bone.getAsJsonObject();
      if (object.has("parent")) {
        parents.put(object.get("name").getAsString(), object.get("parent").getAsString());
      }
    }
    final float[] bounds = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
    for (final JsonElement bone : bones) {
      final JsonObject object = bone.getAsJsonObject();
      String name = object.get("name").getAsString();
      boolean inside = false;
      boolean armour = false;
      for (String at = name; at != null; at = parents.get(at)) {
        armour |= at.startsWith("armor_");
        inside |= at.equals(part);
      }
      if (!inside || armour || !object.has("cubes")) {
        continue;
      }
      for (final JsonElement cube : object.getAsJsonArray("cubes")) {
        final JsonObject box = cube.getAsJsonObject();
        final float inflate = box.has("inflate") ? box.get("inflate").getAsFloat() : 0.0F;
        final JsonArray origin = box.getAsJsonArray("origin");
        final JsonArray size = box.getAsJsonArray("size");
        bounds[0] = Math.min(bounds[0], origin.get(1).getAsFloat() - inflate);
        bounds[1] =
            Math.max(bounds[1], origin.get(1).getAsFloat() + size.get(1).getAsFloat() + inflate);
        bounds[2] = Math.min(bounds[2], origin.get(2).getAsFloat() - inflate);
        bounds[3] =
            Math.max(bounds[3], origin.get(2).getAsFloat() + size.get(2).getAsFloat() + inflate);
      }
    }
    return bounds;
  }

  @ParameterizedTest(name = "{0} {1}")
  @CsvSource({
    "player_wide, left_leg",
    "player_wide, head",
    "player_slim, right_leg",
    "player_wide, right_arm",
    "player_slim, left_arm"
  })
  @DisplayName("a piece is measured from its own cubes, with its cut end and without armour")
  void measures(final String rig, final String part) throws IOException {
    final float[] bounds = jsonBounds(rig, part);
    final PieceShape shape =
        PieceShape.of(
            BakedRigs.bone(BakedRigs.load(rig), part), b -> b.getName().startsWith("armor_"));
    assertEquals((bounds[0] + bounds[1]) / 32.0F, shape.centre().y(), 1.0e-4F);
    assertEquals((bounds[3] - bounds[2]) / 32.0F, shape.halfDepth(), 1.0e-4F);
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"left_arm", "head"})
  @DisplayName("a piece with nothing left to draw has no size")
  void empty(final String part) throws IOException {
    final PieceShape shape =
        PieceShape.of(BakedRigs.bone(BakedRigs.load("player_wide"), part), b -> true);
    assertEquals(0.0F, shape.halfDepth());
  }
}
