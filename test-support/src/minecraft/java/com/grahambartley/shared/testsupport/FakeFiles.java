package com.grahambartley.shared.testsupport;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resource.DirectoryResourcePack;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourcePack;
import net.minecraft.resource.ResourcePackInfo;
import net.minecraft.resource.ResourcePackSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record FakeFiles(List<Map<Identifier, String>> packs) implements ResourceManager {

  public FakeFiles(final Map<Identifier, String> files) {
    this(List.of(files));
  }

  @Override
  public Optional<Resource> getResource(final Identifier id) {
    final List<Resource> copies = getAllResources(id);
    return copies.isEmpty() ? Optional.empty() : Optional.of(copies.getLast());
  }

  @Override
  public Set<String> getAllNamespaces() {
    return ids().map(Identifier::getNamespace).collect(Collectors.toSet());
  }

  @Override
  public List<Resource> getAllResources(final Identifier id) {
    final List<Resource> copies = new ArrayList<>();
    for (int index = 0; index < packs.size(); index++) {
      final String text = packs.get(index).get(id);
      if (text != null) {
        copies.add(resource("pack " + index, text));
      }
    }
    return copies;
  }

  @Override
  public Map<Identifier, Resource> findResources(
      final String startingPath, final Predicate<Identifier> allowed) {
    final Map<Identifier, Resource> found = new HashMap<>();
    findAllResources(startingPath, allowed)
        .forEach((id, copies) -> found.put(id, copies.getLast()));
    return found;
  }

  @Override
  public Map<Identifier, List<Resource>> findAllResources(
      final String startingPath, final Predicate<Identifier> allowed) {
    final Map<Identifier, List<Resource>> found = new HashMap<>();
    ids()
        .filter(id -> id.getPath().startsWith(startingPath + "/") && allowed.test(id))
        .forEach(id -> found.put(id, getAllResources(id)));
    return found;
  }

  @Override
  public Stream<ResourcePack> streamResourcePacks() {
    return Stream.empty();
  }

  private Stream<Identifier> ids() {
    return packs.stream().flatMap(pack -> pack.keySet().stream()).distinct();
  }

  private static Resource resource(final String pack, final String text) {
    final ResourcePackInfo info =
        new ResourcePackInfo(pack, Text.literal(pack), ResourcePackSource.NONE, Optional.empty());
    return new Resource(
        new DirectoryResourcePack(info, Path.of(pack)),
        () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
  }
}
