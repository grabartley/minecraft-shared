package com.grahambartley.shared.datafiles.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.DataResult;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class FieldPathTest {

  private static DataResult<Integer> wrong(final String message) {
    return DataResult.error(() -> message);
  }

  private static DataResult<Integer> wrong(final String field, final String message) {
    return FieldPath.inside(field, () -> wrong(message));
  }

  private static String message(final DataResult<?> result) {
    return result.error().orElseThrow().message();
  }

  @SafeVarargs
  private static DataResult<Integer> joined(final DataResult<Integer>... results) {
    return wrong(Stream.of(results).map(FieldPathTest::message).collect(Collectors.joining("; ")));
  }

  @Test
  @DisplayName("a good value passes through")
  void goodValue() {
    assertEquals(4, FieldPath.inside("lamp", () -> DataResult.success(4)).getOrThrow());
  }

  static Stream<Arguments> mistakes() {
    return Stream.of(
        mistake("one field", () -> wrong("bad"), "room: bad"),
        mistake("a field in a field", () -> wrong("lamp", "bad"), "room: lamp: bad"),
        mistake(
            "a missing field",
            () -> FieldPath.missing("lamp"),
            "room: lamp: this field is missing"),
        mistake(
            "several fields",
            () -> joined(wrong("lamp", "bad"), FieldPath.missing("door")),
            "room: lamp: bad; room: door: this field is missing"),
        mistake(
            "the same mistake twice",
            () -> joined(wrong("lamp", "bad"), wrong("lamp", "bad")),
            "room: lamp: bad; room: lamp: bad"),
        mistake(
            "one mistake that begins like another",
            () -> joined(wrong("lamp", "bad 1"), wrong("lamp", "bad 15")),
            "room: lamp: bad 1; room: lamp: bad 15"),
        mistake(
            "a mistake of its own before a field's",
            () -> joined(wrong("bad"), wrong("lamp", "bad")),
            "room: bad; room: lamp: bad"),
        mistake(
            "a mistake of its own after a field's",
            () -> joined(wrong("lamp", "bad"), wrong("bad")),
            "room: lamp: bad; room: bad"),
        mistake(
            "a mistake of its own between two fields'",
            () -> joined(wrong("lamp", "bad"), wrong("bad"), wrong("door", "bad")),
            "room: lamp: bad; room: bad; room: door: bad"),
        mistake(
            "a mistake after a first choice that did not fit",
            () -> {
              wrong("lamp", "bad");
              return wrong("no choice fits");
            },
            "room: no choice fits"),
        mistake(
            "a reader that throws",
            () -> {
              throw new IllegalStateException("broken");
            },
            "room: java.lang.IllegalStateException: broken"));
  }

  private static Arguments mistake(
      final String name, final Supplier<DataResult<Integer>> read, final String error) {
    return Arguments.of(name, read, error);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("mistakes")
  void namesEveryMistake(
      final String name, final Supplier<DataResult<Integer>> read, final String error) {
    assertEquals(error, message(FieldPath.inside("room", read)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("mistakes")
  @DisplayName("nothing of one mistake is left for the next read")
  void startsClean(final String name, final Supplier<DataResult<Integer>> read) {
    FieldPath.inside("room", read);
    assertEquals("hall: bad", message(wrong("hall", "bad")));
  }
}
