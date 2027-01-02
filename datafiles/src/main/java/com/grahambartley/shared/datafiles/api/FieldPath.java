package com.grahambartley.shared.datafiles.api;

import com.mojang.serialization.DataResult;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

final class FieldPath {

  private static final ThreadLocal<FieldPath> READING = ThreadLocal.withInitial(FieldPath::new);

  private final Deque<Step> steps = new ArrayDeque<>();

  private FieldPath() {}

  static <T> DataResult<T> file(final Supplier<DataResult<T>> read) {
    return within("", read);
  }

  static <T> DataResult<T> inside(final String field, final Supplier<DataResult<T>> read) {
    return within(field + ": ", read);
  }

  static <T> DataResult<T> missing(final String field) {
    final FieldPath path = READING.get();
    final String named = path.keep(path.to(field + ": ") + "this field is missing");
    return DataResult.error(() -> named);
  }

  private static <T> DataResult<T> within(final String field, final Supplier<DataResult<T>> read) {
    final FieldPath path = READING.get();
    final Step step = new Step(field, new LinkedHashSet<>());
    path.steps.addLast(step);
    final DataResult<T> result;
    try {
      result = caught(read);
    } finally {
      path.steps.removeLast();
    }
    return result
        .error()
        .map(
            error -> {
              final String named = path.keep(step.named(path.to(field), error.message()));
              return result.mapError(ignored -> named);
            })
        .orElse(result);
  }

  private static <T> DataResult<T> caught(final Supplier<DataResult<T>> read) {
    try {
      return read.get();
    } catch (RuntimeException error) {
      return DataResult.error(error::toString);
    }
  }

  private String to(final String field) {
    return steps.stream().map(Step::field).collect(Collectors.joining()) + field;
  }

  private String keep(final String error) {
    if (!steps.isEmpty()) {
      steps.getLast().errors().add(error);
    }
    return error;
  }

  private record Step(String field, Set<String> errors) {

    private String named(final String path, final String message) {
      final List<String> ofFields = errors.stream().filter(message::contains).toList();
      return ofFields.isEmpty() ? path + message : String.join("; ", ofFields);
    }
  }
}
