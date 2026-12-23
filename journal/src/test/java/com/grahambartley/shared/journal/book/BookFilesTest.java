package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BookFilesTest {

  private static final Identifier BOOK = Identifier.of("journal_test", "notebook");
  private static final Identifier PEOPLE = Identifier.of("journal_test", "people");
  private static final String CONTENTS = "assets/journal_test/patchouli_books/notebook/en_us/";

  private static final String CATEGORY =
      "{\"name\": \"a\", \"description\": \"b\", \"icon\": \"minecraft:map\"}";
  private static final String ENTRY =
      "{\"name\": \"a\", \"icon\": \"minecraft:map\", \"pages\": [],"
          + " \"category\": \"journal_test:people\"}";

  @TempDir private Path jar;

  private void write(final String path, final String json) throws IOException {
    final Path file = jar.resolve(path);
    Files.createDirectories(file.getParent());
    Files.writeString(file, json);
  }

  private Book read() {
    return BookFiles.read(BOOK, path -> Optional.of(jar.resolve(path)).filter(Files::exists));
  }

  @Test
  @DisplayName("a book is read from the files Patchouli reads, folders in entry ids included")
  void contents() throws IOException {
    write("data/journal_test/patchouli_books/notebook/book.json", "{\"dont_generate_book\": true}");
    write(CONTENTS + "categories/people.json", CATEGORY);
    write(CONTENTS + "entries/people/fence.json", ENTRY);
    write(CONTENTS + "entries/people/notes.txt", "not an entry");
    final Book book = read();
    assertTrue(book.cover().orElseThrow().get("dont_generate_book").getAsBoolean());
    assertEquals(List.of(new BookCategory(PEOPLE, Optional.empty(), false)), book.categories());
    assertEquals(
        List.of(
            new BookEntry(
                Identifier.of("journal_test", "people/fence"),
                PEOPLE,
                Optional.empty(),
                Optional.empty(),
                false)),
        book.entries());
  }

  @Test
  @DisplayName("a broken file is reported by name and the rest of the book is still read")
  void broken() throws IOException {
    write("data/journal_test/patchouli_books/notebook/book.json", "[]");
    write(CONTENTS + "categories/people.json", CATEGORY);
    write(CONTENTS + "entries/people/cut_off.json", "{\"name\": ");
    write(CONTENTS + "entries/people/fence.json", ENTRY);
    write(CONTENTS + "entries/people/no_category.json", "{}");
    write(CONTENTS + "entries/people/not an id.json", ENTRY);
    final Book book = read();
    assertEquals(Optional.empty(), book.cover());
    assertEquals(1, book.categories().size());
    assertEquals(1, book.entries().size());
    assertEquals(
        List.of(
            "book.json",
            "entries/people/cut_off.json",
            "entries/people/no_category.json",
            "entries/people/not an id.json"),
        book.unreadable().stream()
            .map(problem -> problem.substring(0, problem.indexOf(" cannot be read: ")))
            .toList());
  }

  @Test
  @DisplayName("comments are fine in book.json and nowhere else, as in Patchouli")
  void comments() throws IOException {
    write(
        "data/journal_test/patchouli_books/notebook/book.json",
        "{\n// the cover\n\"name\": \"a\"}");
    write(CONTENTS + "categories/people.json", "// people\n" + CATEGORY);
    final Book book = read();
    assertEquals("a", book.cover().orElseThrow().get("name").getAsString());
    assertEquals(1, book.unreadable().size());
    assertTrue(book.unreadable().getFirst().startsWith("categories/people.json "));
  }

  @Test
  @DisplayName("a folder named like a file is walked and not read as one")
  void folderNamedLikeAFile() throws IOException {
    write(CONTENTS + "categories/odd.json/people.json", CATEGORY);
    final Book book = read();
    assertEquals(1, book.categories().size());
    assertEquals(List.of(), book.unreadable());
  }

  @Test
  @DisplayName("files and folders that cannot be opened are reported")
  void unopenable() {
    final Book book = BookFiles.read(BOOK, path -> Optional.of(jar.resolve(path)));
    assertEquals(
        List.of("book.json", "categories", "entries"),
        book.unreadable().stream()
            .map(problem -> problem.substring(0, problem.indexOf(" cannot be read: ")))
            .toList());
  }

  @Test
  @DisplayName("a book with no files is empty")
  void missing() {
    assertEquals(new Book(BOOK, Optional.empty(), List.of(), List.of(), List.of()), read());
  }
}
