package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BookTest {

  private static final Identifier ID = id("notebook");
  private static final Identifier GEAR = id("gear");
  private static final Identifier TOOLS = id("tools");
  private static final Identifier FOUND = id("found");
  private static final Identifier SECRET = id("secret");
  private static final JsonObject COVER =
      JsonParser.parseString(
              """
              {"name": "Notebook", "use_resource_pack": true, "dont_generate_book": true,
               "custom_book_item": "journal_test:notebook"}
              """)
          .getAsJsonObject();

  private static Identifier id(final String path) {
    return Identifier.of("journal_test", path);
  }

  private static BookEntry open(final String name, final Identifier category) {
    return new BookEntry(id(name), category, Optional.empty(), Optional.empty(), false);
  }

  private static BookEntry gated(
      final String name, final Identifier category, final Identifier advancement) {
    return new BookEntry(id(name), category, Optional.of(advancement), Optional.empty(), true);
  }

  private static Book book(final List<BookCategory> categories, final BookEntry... entries) {
    return new Book(ID, Optional.of(COVER), categories, List.of(entries), List.of());
  }

  private static BookCategory top(final Identifier id, final boolean secret) {
    return new BookCategory(id, Optional.empty(), secret);
  }

  @Test
  @DisplayName("an entry is found by its id, and a wrong id fails loudly")
  void entry() {
    final BookEntry rope = open("rope", GEAR);
    final Book book = book(List.of(), rope);
    assertEquals(rope, book.entry(id("rope")));
    assertThrows(IllegalArgumentException.class, () -> book.entry(id("no_such_entry")));
  }

  @Test
  @DisplayName("the share counts open entries, and drops ones whose advancement is not counted")
  void openShare() {
    final Book book =
        book(
            List.of(),
            open("rope", GEAR),
            gated("vault", GEAR, FOUND),
            gated("map", GEAR, id("map")),
            gated("surprise", GEAR, SECRET));
    assertEquals(33, book.openShare(id -> !id.equals(SECRET), id -> false));
    assertEquals(66, book.openShare(id -> !id.equals(SECRET), Set.of(FOUND, SECRET)::contains));
    assertEquals(100, book.openShare(id -> !id.equals(SECRET), id -> true));
  }

  @Test
  @DisplayName("a book with nothing to count is not open at all")
  void openShareOfNothing() {
    assertEquals(0, book(List.of()).openShare(id -> true, id -> true));
    assertEquals(
        0, book(List.of(), gated("vault", GEAR, FOUND)).openShare(id -> false, id -> true));
  }

  @Test
  @DisplayName("a book that hides what it should has no problems")
  void sound() {
    final Book book =
        book(
            List.of(top(GEAR, false), top(TOOLS, true)),
            open("rope", GEAR),
            gated("vault", GEAR, FOUND),
            gated("drill", TOOLS, FOUND));
    assertEquals(List.of(), book.problems(FOUND::equals));
  }

  @Test
  @DisplayName("an entry that would show as locked is a problem")
  void lockedEntry() {
    final Book book =
        book(
            List.of(top(GEAR, false)),
            open("rope", GEAR),
            new BookEntry(id("vault"), GEAR, Optional.of(FOUND), Optional.empty(), false));
    final List<String> problems = book.problems(id -> true);
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("entry journal_test:vault "));
  }

  @Test
  @DisplayName("an entry that waits for an advancement nobody can earn is a problem")
  void missingAdvancement() {
    final Book book =
        book(List.of(top(GEAR, false)), open("rope", GEAR), gated("vault", GEAR, FOUND));
    final List<String> problems = book.problems(id -> false);
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().contains("journal_test:found, which does not exist"));
  }

  @Test
  @DisplayName("a category locks when all it holds, child categories included, can be hidden")
  void lockedCategory() {
    final Book book =
        book(
            List.of(top(GEAR, false), new BookCategory(TOOLS, Optional.of(GEAR), true)),
            gated("drill", TOOLS, FOUND));
    final List<String> problems = book.problems(id -> true);
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("category journal_test:gear "));
  }

  @Test
  @DisplayName("one open entry in a child category keeps its parent showing")
  void openChild() {
    final Book book =
        book(
            List.of(top(GEAR, false), new BookCategory(TOOLS, Optional.of(GEAR), false)),
            gated("vault", GEAR, FOUND),
            open("drill", TOOLS));
    assertEquals(List.of(), book.problems(id -> true));
  }

  @Test
  @DisplayName("categories that name each other as parent do not hang the check")
  void loop() {
    final Book book =
        book(
            List.of(
                new BookCategory(GEAR, Optional.of(TOOLS), false),
                new BookCategory(TOOLS, Optional.of(GEAR), false)));
    assertEquals(List.of(), book.problems(id -> true));
  }

  @Test
  @DisplayName("a category nobody wrote is a problem for an entry or a category put in it")
  void missingCategory() {
    final Book book =
        book(List.of(new BookCategory(TOOLS, Optional.of(GEAR), false)), open("rope", GEAR));
    final List<String> problems = book.problems(id -> true);
    assertEquals(2, problems.size());
    assertTrue(problems.getFirst().startsWith("entry journal_test:rope "));
    assertTrue(problems.getLast().startsWith("category journal_test:tools "));
  }

  @Test
  @DisplayName("a file that could not be read is a problem")
  void unreadable() {
    final Book book =
        new Book(ID, Optional.of(COVER), List.of(), List.of(), List.of("entries/a.json broke"));
    assertEquals(List.of("entries/a.json broke"), book.problems(id -> true));
  }

  @Test
  @DisplayName("a cover with the wrong kind of value is a problem")
  void mistypedCover() {
    final JsonObject cover = COVER.deepCopy();
    cover.add("use_resource_pack", new JsonObject());
    final List<String> problems =
        new Book(ID, Optional.of(cover), List.of(), List.of(), List.of()).problems(id -> true);
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("book.json cannot be read: "));
  }

  @Test
  @DisplayName("an entry whose advancement is not an id is a problem, since everyone can read it")
  void brokenAdvancement() {
    final Book book =
        book(
            List.of(top(GEAR, false)),
            new BookEntry(id("vault"), GEAR, Optional.empty(), Optional.of("Found It"), true));
    final List<String> problems = book.problems(id -> true);
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().contains("\"Found It\", which is not a valid id"));
  }

  @Test
  @DisplayName("a missing cover, or one that Patchouli skips or gives a second item, is a problem")
  void cover() {
    assertEquals(
        List.of("there is no readable book.json for journal_test:notebook"),
        new Book(ID, Optional.empty(), List.of(), List.of(), List.of()).problems(id -> true));
    assertEquals(
        4,
        new Book(ID, Optional.of(new JsonObject()), List.of(), List.of(), List.of())
            .problems(id -> true)
            .size());
  }
}
