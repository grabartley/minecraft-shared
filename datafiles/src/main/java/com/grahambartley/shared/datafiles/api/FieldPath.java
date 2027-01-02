package com.grahambartley.shared.datafiles.api;

import com.mojang.serialization.DataResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Supplier;

final class FieldPath {

  private static final ThreadLocal<FieldPath> READING = ThreadLocal.withInitial(FieldPath::new);

  private final Deque<Step> steps = new ArrayDeque<>();

  private FieldPath() {}

  static <T> DataResult<T> inside(final String field, final Supplier<DataResult<T>> read) {
    final FieldPath path = READING.get();
    final Step step = new Step(field, new ArrayList<>());
    path.steps.addLast(step);
    final DataResult<T> result;
    try {
      result = read.get();
    } finally {
      path.steps.removeLast();
    }
    return result
        .error()
        .map(
            error -> {
              final String message = error.message();
              final String named =
                  step.holdsNamed(message) ? path.keep(message) : path.name(field, message);
              return result.mapError(ignored -> named);
            })
        .orElse(result);
  }

  static <T> DataResult<T> missing(final String field) {
    final String named = READING.get().name(field, "this field is missing");
    return DataResult.error(() -> named);
  }

  private String name(final String field, final String error) {
    final StringBuilder whole = new StringBuilder();
    steps.forEach(step -> whole.append(step.field()).append(": "));
    return keep(whole.append(field).append(": ").append(error).toString());
  }

  private String keep(final String error) {
    if (!steps.isEmpty()) {
      steps.getLast().named().add(error);
    }
    return error;
  }

  private record Step(String field, List<String> named) {

    private boolean holdsNamed(final String error) {
      return named.stream().anyMatch(error::contains);
    }
  }
}
