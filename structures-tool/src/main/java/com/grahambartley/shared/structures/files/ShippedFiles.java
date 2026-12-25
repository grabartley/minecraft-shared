package com.grahambartley.shared.structures.files;

import com.grahambartley.shared.structures.nbt.NbtFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Stream;

final class ShippedFiles {

  record Synced(int rewritten, int deleted) {}

  private ShippedFiles() {}

  static List<String> differences(
      final Path generated,
      final Set<String> written,
      final Path shipped,
      final List<String> ownedFolders) {
    final List<String> found = new ArrayList<>();
    for (final String relative : written) {
      final Path theirs = shipped.resolve(relative);
      if (!Files.exists(theirs)) {
        found.add("not shipped: " + relative);
      } else if (!sameContent(generated.resolve(relative), theirs)) {
        found.add("differs: " + relative);
      }
    }
    for (final String relative : stale(shipped, ownedFolders, written)) {
      found.add("not generated: " + relative);
    }
    return found;
  }

  static Synced sync(
      final Path generated,
      final Set<String> written,
      final Path shipped,
      final List<String> ownedFolders) {
    int rewritten = 0;
    for (final String relative : written) {
      final Path ours = generated.resolve(relative);
      final Path theirs = shipped.resolve(relative);
      if (!Files.exists(theirs) || !sameContent(ours, theirs)) {
        copy(ours, theirs);
        rewritten++;
      }
    }
    final List<String> stale = stale(shipped, ownedFolders, written);
    stale.forEach(file -> delete(shipped.resolve(file)));
    return new Synced(rewritten, stale.size());
  }

  private static List<String> stale(
      final Path shipped, final List<String> ownedFolders, final Set<String> written) {
    final SortedSet<String> found = new TreeSet<>();
    for (final String folder : ownedFolders) {
      final Path dir = shipped.resolve(folder);
      if (!Files.isDirectory(dir)) {
        continue;
      }
      try (Stream<Path> walk = Files.walk(dir)) {
        walk.filter(Files::isRegularFile)
            .map(file -> shipped.relativize(file).toString().replace('\\', '/'))
            .filter(file -> !written.contains(file))
            .forEach(found::add);
      } catch (final IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    return List.copyOf(found);
  }

  private static boolean sameContent(final Path ours, final Path theirs) {
    if (ours.toString().endsWith(".nbt")) {
      return Arrays.equals(NbtFiles.payload(ours), readable(theirs));
    }
    try {
      return Arrays.equals(Files.readAllBytes(ours), Files.readAllBytes(theirs));
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static byte[] readable(final Path nbt) {
    try {
      return NbtFiles.payload(nbt);
    } catch (final UncheckedIOException e) {
      return null;
    }
  }

  private static void copy(final Path from, final Path to) {
    try {
      Files.createDirectories(to.getParent());
      Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void delete(final Path file) {
    try {
      Files.delete(file);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
