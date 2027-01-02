package com.grahambartley.shared.datafiles.api;

import com.mojang.serialization.DataResult;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class FieldPath {

  private static final ThreadLocal<FieldPath> READING = ThreadLocal.withInitial(FieldPath::new);
  private static final String BETWEEN_ERRORS = "; ";

  private final Deque<Step> steps = new ArrayDeque<>();

  private FieldPath() {}

  static <T> DataResult<T> inside(final String field, final Supplier<DataResult<T>> read) {
    final FieldPath path = READING.get();
    final Step step = new Step(field, new HashSet<>());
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

  static <T> DataResult<T> missing(final String field) {
    final FieldPath path = READING.get();
    final String named = path.keep(path.to(field) + "this field is missing");
    return DataResult.error(() -> named);
  }

  private static <T> DataResult<T> caught(final Supplier<DataResult<T>> read) {
    try {
      return read.get();
    } catch (RuntimeException error) {
      return DataResult.error(error::toString);
    }
  }

  private String to(final String field) {
    final StringBuilder whole = new StringBuilder();
    steps.forEach(step -> whole.append(step.field()).append(": "));
    return whole.append(field).append(": ").toString();
  }

  private String keep(final String error) {
    if (!steps.isEmpty()) {
      steps.getLast().errors().add(error);
    }
    return error;
  }

  private record Step(String field, Set<String> errors) {

    private String named(final String path, final String message) {
      if (errors.isEmpty()) {
        return path + message;
      }
      final Matcher known = knownErrors().matcher(message);
      final StringBuilder whole = new StringBuilder();
      int read = 0;
      while (known.find()) {
        whole.append(namedRest(path, message.substring(read, known.start()))).append(known.group());
        read = known.end();
      }
      return whole.append(namedRest(path, message.substring(read))).toString();
    }

    private Pattern knownErrors() {
      return Pattern.compile(
          errors.stream()
              .sorted(Comparator.comparingInt(String::length).reversed())
              .map(Pattern::quote)
              .collect(Collectors.joining("|")));
    }

    private static String namedRest(final String path, final String rest) {
      if (rest.isEmpty() || rest.equals(BETWEEN_ERRORS)) {
        return rest;
      }
      return rest.startsWith(BETWEEN_ERRORS)
          ? BETWEEN_ERRORS + path + rest.substring(BETWEEN_ERRORS.length())
          : path + rest;
    }
  }
}
