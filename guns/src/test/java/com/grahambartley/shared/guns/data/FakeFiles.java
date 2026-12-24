package com.grahambartley.shared.guns.data;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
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

public record FakeFiles(Map<Identifier, String> files) implements ResourceManager {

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
