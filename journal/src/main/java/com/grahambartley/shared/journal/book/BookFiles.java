package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.grahambartley.shared.journal.JournalModule;
import com.grahambartley.shared.journal.api.Journal;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.InvalidIdentifierException;
import net.minecraft.util.JsonHelper;

public final class BookFiles {

  private static final String JSON = ".json";
  private static final Map<Identifier, Book> BOOKS = new ConcurrentHashMap<>();

  private BookFiles() {}

  static Book of(final Identifier id) {
    return BOOKS.computeIfAbsent(
        id,
        book ->
            read(
                book,
                path ->
                    FabricLoader.getInstance()
                        .getModContainer(book.getNamespace())
                        .flatMap(mod -> mod.findPath(path))));
  }

  static Book read(final Identifier id, final Function<String, Optional<Path>> files) {
    final String book = id.getNamespace() + "/patchouli_books/" + id.getPath();
    final String contents = "assets/" + book + "/en_us/";
    final List<String> unreadable = new ArrayList<>();
    return new Book(
        id,
        files
            .apply("data/" + book + "/book.json")
            .flatMap(file -> parsed(file, "book.json", found -> json(found, true), unreadable)),
        files
            .apply(contents + "categories")
            .map(root -> folder(id, root, BookCategory::read, unreadable))
            .orElse(List.of()),
        files
            .apply(contents + "entries")
            .map(root -> folder(id, root, BookEntry::read, unreadable))
            .orElse(List.of()),
        unreadable);
  }

  private static <T> List<T> folder(
      final Identifier book,
      final Path root,
      final BiFunction<Identifier, JsonObject, T> read,
      final List<String> unreadable) {
    try (Stream<Path> files = Files.walk(root)) {
      return files
          .filter(file -> file.toString().endsWith(JSON) && Files.isRegularFile(file))
          .sorted()
          .flatMap(
              file ->
                  parsed(
                      file,
                      root.getFileName() + "/" + root.relativize(file),
                      found -> read.apply(id(book, root, found), json(found, false)),
                      unreadable)
                      .stream())
          .toList();
    } catch (final IOException | UncheckedIOException unlistable) {
      unreadable.add(root.getFileName() + " cannot be read: " + unlistable);
      return List.of();
    }
  }

  private static <T> Optional<T> parsed(
      final Path file,
      final String name,
      final Function<Path, T> read,
      final List<String> unreadable) {
    try {
      return Optional.of(read.apply(file));
    } catch (final JsonParseException | InvalidIdentifierException | UncheckedIOException broken) {
      unreadable.add(name + " cannot be read: " + broken.getMessage());
      return Optional.empty();
    }
  }

  private static Identifier id(final Identifier book, final Path root, final Path file) {
    final String path =
        root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
    return Identifier.of(book.getNamespace(), path.substring(0, path.length() - JSON.length()));
  }

  private static JsonObject json(final Path file, final boolean lenient) {
    try (Reader reader = Files.newBufferedReader(file)) {
      return JsonHelper.deserialize(reader, lenient);
    } catch (final IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  public static List<String> problems(final MinecraftServer server, final Journal journal) {
    return of(journal.id()).problems(id -> server.getAdvancementLoader().get(id) != null);
  }

  public static void logProblems(final MinecraftServer server) {
    for (final Journal journal : RegisteredJournals.all()) {
      for (final String problem : problems(server, journal)) {
        JournalModule.LOGGER.warn("Journal {}: {}", journal.id(), problem);
      }
    }
  }
}
