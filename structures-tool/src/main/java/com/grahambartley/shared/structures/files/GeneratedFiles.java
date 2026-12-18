package com.grahambartley.shared.structures.files;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class GeneratedFiles {

  @FunctionalInterface
  public interface Generator {
    List<String> generate(OutputTree out, Path shipped);
  }

  public static final String MATCHES = "Generated files match what ships.";

  private GeneratedFiles() {}

  public static List<String> write(
      final Path root,
      final Path scratch,
      final List<String> ownedFolders,
      final Generator generator,
      final Consumer<String> report) {
    apart(scratch, root);
    final OutputTree out = fresh(scratch);
    final List<String> problems = generator.generate(out, root);
    if (!problems.isEmpty()) {
      return List.copyOf(problems);
    }
    final GeneratedSync.Result result =
        GeneratedSync.apply(scratch, out.written(), root, ownedFolders);
    report.accept(summary(out.written().size(), result));
    return List.of();
  }

  public static List<String> check(
      final Path shipped,
      final Path scratch,
      final List<String> ownedFolders,
      final Generator generator,
      final Consumer<String> report) {
    apart(scratch, shipped);
    final OutputTree out = fresh(scratch);
    final List<String> generatorProblems = generator.generate(out, shipped);
    final List<String> problems =
        new ArrayList<>(ShippedDiff.differences(scratch, out.written(), shipped, ownedFolders));
    problems.addAll(generatorProblems);
    if (problems.isEmpty()) {
      report.accept(MATCHES);
    }
    return problems;
  }

  public static String summary(final int generated, final GeneratedSync.Result result) {
    return "Generated "
        + generated
        + " files, rewrote "
        + result.rewritten()
        + " and deleted "
        + result.deleted()
        + ".";
  }

  private static void apart(final Path scratch, final Path target) {
    final Path a = scratch.toAbsolutePath().normalize();
    final Path b = target.toAbsolutePath().normalize();
    if (a.startsWith(b) || b.startsWith(a)) {
      throw new IllegalArgumentException(
          "The scratch folder " + scratch + " must sit apart from " + target);
    }
  }

  private static OutputTree fresh(final Path scratch) {
    if (Files.exists(scratch)) {
      try (Stream<Path> walk = Files.walk(scratch)) {
        for (final Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
          Files.delete(path);
        }
      } catch (final IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    return new OutputTree(scratch);
  }
}
