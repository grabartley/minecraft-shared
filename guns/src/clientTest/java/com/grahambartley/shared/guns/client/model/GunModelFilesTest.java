package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourcePack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunModelFilesTest {

  private record Files(Map<Identifier, String> files) implements ResourceManager {

    @Override
    public Optional<Resource> getResource(final Identifier id) {
      return Optional.ofNullable(files.get(id))
          .map(
              text ->
                  new Resource(
                      null, () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8))));
    }

    @Override
    public Set<String> getAllNamespaces() {
      return files.keySet().stream().map(Identifier::getNamespace).collect(Collectors.toSet());
    }

    @Override
    public List<Resource> getAllResources(final Identifier id) {
      return getResource(id).stream().toList();
    }

    @Override
    public Map<Identifier, Resource> findResources(
        final String startingPath, final Predicate<Identifier> allowed) {
      final Map<Identifier, Resource> found = new HashMap<>();
      files.keySet().stream()
          .filter(id -> id.getPath().startsWith(startingPath + "/") && allowed.test(id))
          .forEach(id -> found.put(id, getResource(id).orElseThrow()));
      return found;
    }

    @Override
    public Map<Identifier, List<Resource>> findAllResources(
        final String startingPath, final Predicate<Identifier> allowed) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Stream<ResourcePack> streamResourcePacks() {
      return Stream.empty();
    }
  }

  private static Identifier id(final String path) {
    return Identifier.of("test", path);
  }

  @Test
  @DisplayName("each file is read under the id of its gun or mod item")
  void reads() {
    final GunModelFiles files =
        GunModelFiles.load(
            new Files(
                Map.of(
                    id("gun_models/pistol.json"),
                    "{\"slots\": {\"barrel\": {\"at\": [8, 10, 4], \"standard\": \"test:item/stub\"},"
                        + " \"muzzle\": {\"at\": [8, 10, 1], \"on_muzzle\": true}}}",
                    id("gun_mod_models/long_barrel.json"),
                    "{\"model\": \"test:item/long_barrel\", \"moves_muzzle\": [0, 0, -3],"
                        + " \"on_guns\": {\"test:rifle\": {\"model\": \"test:item/rifle_barrel\"}}}",
                    id("gun_mod_models/camo.json"),
                    "{\"textures\": {\"test:item/steel\": \"test:item/camo\"}}")));
    assertEquals(Set.of(id("pistol")), files.guns().keySet());
    assertEquals(
        new SlotPlace(new Vec3d(8, 10, 1), true, Optional.empty()),
        files.guns().get(id("pistol")).slots().get("muzzle"));
    assertEquals(
        new PartModel(Optional.of(id("item/long_barrel")), Optional.of(new Vec3d(0, 0, -3))),
        files.mods().get(id("long_barrel")).on(id("pistol")));
    assertEquals(
        new PartModel(Optional.of(id("item/rifle_barrel")), Optional.of(new Vec3d(0, 0, -3))),
        files.mods().get(id("long_barrel")).on(id("rifle")));
    assertEquals(
        Set.of(id("item/stub"), id("item/long_barrel"), id("item/rifle_barrel")),
        Set.copyOf(files.parts()));
    assertEquals(List.of(id("item/camo")), files.textures());
  }

  @Test
  @DisplayName("a broken file is named and skipped, and the others still load")
  void skipsBroken() {
    final List<String> problems = new ArrayList<>();
    final GunModelFiles files =
        GunModelFiles.load(
            new Files(
                Map.of(
                    id("gun_models/good.json"), "{\"slots\": {}}",
                    id("gun_models/not_json.json"), "{",
                    id("gun_models/half_right.json"),
                        "{\"slots\": {\"optic\": {\"at\": [1, 2, 3]}, \"stock\": {}}}",
                    id("gun_mod_models/bad_model.json"), "{\"model\": \"NOT AN ID\"}")),
            problems::add);
    assertEquals(Set.of(id("good")), files.guns().keySet());
    assertEquals(Set.of(), files.mods().keySet());
    assertEquals(3, problems.size());
    for (final String broken : List.of("not_json", "half_right", "bad_model")) {
      assertTrue(problems.stream().anyMatch(problem -> problem.contains("test:" + broken)));
    }
  }
}
