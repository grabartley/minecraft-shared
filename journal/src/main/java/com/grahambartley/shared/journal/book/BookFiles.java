package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

final class BookFiles {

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
    return new Book(
        id,
        files.apply("data/" + book + "/book.json").map(BookFiles::json),
        files
            .apply(contents + "categories")
            .map(root -> folder(id, root, BookCategory::read))
            .orElse(List.of()),
        files
            .apply(contents + "entries")
            .map(root -> folder(id, root, BookEntry::read))
            .orElse(List.of()));
  }

  private static <T> List<T> folder(
      final Identifier book, final Path root, final BiFunction<Identifier, JsonObject, T> read) {
    try (Stream<Path> files = Files.walk(root)) {
      return files
          .filter(file -> file.toString().endsWith(JSON))
          .sorted()
          .map(file -> read.apply(id(book, root, file), json(file)))
          .toList();
    } catch (final IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  private static Identifier id(final Identifier book, final Path root, final Path file) {
    final String path =
        root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
    return Identifier.of(book.getNamespace(), path.substring(0, path.length() - JSON.length()));
  }

  private static JsonObject json(final Path file) {
    try (Reader reader = Files.newBufferedReader(file)) {
      return JsonParser.parseReader(reader).getAsJsonObject();
    } catch (final IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }
}
