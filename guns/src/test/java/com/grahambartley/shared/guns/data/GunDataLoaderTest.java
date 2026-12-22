package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunDataLoaderTest {

  private static final Identifier GOOD = Identifier.of("test", "good");
  private static final Identifier BAD = Identifier.of("test", "bad");

  private static JsonElement json(final String text) {
    return JsonParser.parseString(text);
  }

  @Test
  @DisplayName("good files load and a broken file is skipped and reported by id")
  void skipsBroken() {
    final List<String> problems = new ArrayList<>();
    final GunData data =
        GunDataLoader.read(
            Map.of(
                GOOD,
                json(
                    "{\"feed\": \"muzzle\", \"ammo\": \"minecraft:iron_nugget\","
                        + " \"reload_steps\": [{\"name\": \"seat\", \"action\": \"seat_round\"}]}"),
                BAD,
                json("{\"feed\": \"muzzle\", \"ammo\": \"minecraft:iron_nugget\"}")),
            Map.of(GOOD, json("{\"items\": \"minecraft:iron_nugget\"}"), BAD, json("{}")),
            Map.of(
                GOOD,
                json("{\"items\": \"minecraft:spyglass\", \"slot\": \"sight\"}"),
                BAD,
                json("[]")),
            problems::add);
    assertEquals(List.of(GOOD), List.copyOf(data.guns().keySet()));
    assertEquals(List.of(GOOD), List.copyOf(data.ammo().keySet()));
    assertEquals(List.of(GOOD), List.copyOf(data.mods().keySet()));
    assertEquals(3, problems.size());
    assertTrue(problems.stream().allMatch(problem -> problem.contains(BAD.toString())));
  }

  @Test
  @DisplayName("files that still use magazine items load, and each old key is reported by id")
  void reportsMagazineItems() {
    final List<String> problems = new ArrayList<>();
    final GunData data =
        GunDataLoader.read(
            Map.of(
                GOOD,
                json(
                    "{\"feed\": \"magazine\", \"ammo\": \"a:b\", \"magazines\": \"a:magazine\","
                        + " \"reload_steps\": [{\"name\": \"in\", \"action\": \"swap_magazine\"}],"
                        + " \"stats\": {\"capacity\": 12}}")),
            Map.of(),
            Map.of(
                GOOD,
                json(
                    "{\"items\": \"a:drum\", \"slot\": \"magazine\","
                        + " \"changes\": {\"magazine_scale\": {\"multiply\": 2}}}")),
            problems::add);
    assertEquals(1, data.guns().size());
    assertEquals(1, data.mods().size());
    assertEquals(2, problems.size());
    assertTrue(problems.get(0).contains(GOOD + " sets magazines"));
    assertTrue(problems.get(1).contains(GOOD + " sets magazine_scale"));
  }

  @Test
  @DisplayName("the reload listener is the module's own")
  void fabricId() {
    assertEquals(Identifier.of("gb_guns", "gun_data"), new GunDataLoader().getFabricId());
  }

  @Test
  @DisplayName("gun data lives in its own data folders")
  void folders() {
    assertEquals("guns", GunDataLoader.GUNS);
    assertEquals("gun_ammo", GunDataLoader.AMMO);
    assertEquals("gun_mods", GunDataLoader.MODS);
  }
}
