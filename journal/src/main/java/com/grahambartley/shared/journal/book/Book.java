package com.grahambartley.shared.journal.book;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

record Book(
    Identifier id,
    Optional<JsonObject> cover,
    List<BookCategory> categories,
    List<BookEntry> entries,
    List<String> unreadable) {

  Book {
    categories = List.copyOf(categories);
    entries = List.copyOf(entries);
    unreadable = List.copyOf(unreadable);
  }

  BookEntry entry(final Identifier entry) {
    return entries.stream()
        .filter(candidate -> candidate.id().equals(entry))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException(id + " has no entry " + entry));
  }

  int openShare(final Predicate<Identifier> counted, final Predicate<Identifier> earned) {
    final List<BookEntry> shown =
        entries.stream()
            .filter(entry -> entry.advancement().map(counted::test).orElse(true))
            .toList();
    if (shown.isEmpty()) {
      return 0;
    }
    final long open =
        shown.stream().filter(entry -> entry.advancement().map(earned::test).orElse(true)).count();
    return (int) (open * 100 / shown.size());
  }

  List<String> problems(final Predicate<Identifier> advancementExists) {
    final List<String> problems = new ArrayList<>(unreadable);
    problems.addAll(coverProblems());
    for (final BookEntry entry : entries) {
      if (!hasCategory(entry.category())) {
        problems.add(
            "entry "
                + entry.id()
                + " is in the category "
                + entry.category()
                + ", which does not exist, so the whole book is empty");
      }
      entry
          .brokenAdvancement()
          .ifPresent(
              name ->
                  problems.add(
                      "entry "
                          + entry.id()
                          + " waits for the advancement \""
                          + name
                          + "\", which is not a valid id, so it is open to everyone"));
      entry
          .advancement()
          .ifPresent(
              advancement -> {
                if (!entry.secret()) {
                  problems.add(
                      "entry "
                          + entry.id()
                          + " waits for an advancement but is not \"secret\", so it shows as"
                          + " locked instead of staying hidden");
                }
                if (!advancementExists.test(advancement)) {
                  problems.add(
                      "entry "
                          + entry.id()
                          + " waits for the advancement "
                          + advancement
                          + ", which does not exist");
                }
              });
    }
    for (final BookCategory category : categories) {
      category
          .parent()
          .filter(parent -> !hasCategory(parent))
          .ifPresent(
              parent ->
                  problems.add(
                      "category "
                          + category.id()
                          + " is in the category "
                          + parent
                          + ", which does not exist, so the whole book is empty"));
      if (!category.secret() && canLock(category, new ArrayList<>())) {
        problems.add(
            "category "
                + category.id()
                + " can have every entry hidden but is not \"secret\", so it shows as locked"
                + " instead of staying hidden");
      }
    }
    return List.copyOf(problems);
  }

  private boolean hasCategory(final Identifier category) {
    return categories.stream().anyMatch(candidate -> candidate.id().equals(category));
  }

  private List<String> coverProblems() {
    if (cover.isEmpty()) {
      return List.of("there is no readable book.json for " + id);
    }
    try {
      return coverProblems(cover.get());
    } catch (final JsonParseException mistyped) {
      return List.of("book.json cannot be read: " + mistyped.getMessage());
    }
  }

  private List<String> coverProblems(final JsonObject json) {
    final List<String> problems = new ArrayList<>();
    if (!json.has("name") || !json.get("name").isJsonPrimitive()) {
      problems.add("book.json has no \"name\", so Patchouli skips the book");
    }
    if (!JsonHelper.getBoolean(json, "use_resource_pack", false)) {
      problems.add("book.json does not set \"use_resource_pack\", so Patchouli skips the book");
    }
    if (!JsonHelper.getBoolean(json, "dont_generate_book", false)) {
      problems.add("book.json does not set \"dont_generate_book\", so the book has two items");
    }
    if (!id.toString().equals(JsonHelper.getString(json, "custom_book_item", ""))) {
      problems.add("book.json does not name " + id + " as its \"custom_book_item\"");
    }
    return problems;
  }

  private boolean canLock(final BookCategory category, final List<Identifier> above) {
    if (above.contains(category.id())) {
      return false;
    }
    above.add(category.id());
    final List<BookEntry> own =
        entries.stream().filter(entry -> entry.category().equals(category.id())).toList();
    final List<BookCategory> children =
        categories.stream()
            .filter(child -> child.parent().filter(category.id()::equals).isPresent())
            .toList();
    return !(own.isEmpty() && children.isEmpty())
        && own.stream().allMatch(entry -> entry.advancement().isPresent())
        && children.stream().allMatch(child -> canLock(child, above));
  }
}
