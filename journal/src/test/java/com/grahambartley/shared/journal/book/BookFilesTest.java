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
    write(CONTENTS + "categories/people.json", "{}");
    write(CONTENTS + "entries/people/fence.json", "{\"category\": \"journal_test:people\"}");
    write(CONTENTS + "entries/people/notes.txt", "not an entry");
    final Book book = read();
    assertTrue(book.cover().orElseThrow().get("dont_generate_book").getAsBoolean());
    assertEquals(List.of(new BookCategory(PEOPLE, Optional.empty(), false)), book.categories());
    assertEquals(
        List.of(
            new BookEntry(
                Identifier.of("journal_test", "people/fence"), PEOPLE, Optional.empty(), false)),
        book.entries());
  }

  @Test
  @DisplayName("a book with no files is empty")
  void missing() {
    assertEquals(new Book(BOOK, Optional.empty(), List.of(), List.of()), read());
  }
}
