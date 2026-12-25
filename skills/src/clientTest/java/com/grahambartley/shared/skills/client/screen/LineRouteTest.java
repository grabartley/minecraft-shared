package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.client.api.SkillStroke;
import com.grahambartley.shared.skills.client.screen.LineRoute.Piece;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class LineRouteTest {

  private static final SkillStroke SOLID = SkillStroke.solid(1, -1);
  private static final SkillStroke DASHED = SOLID.dashed(3, 2);

  @Test
  @DisplayName("Skills in one row are joined by one straight piece")
  void straight() {
    assertEquals(
        List.of(new Piece(10, 50, 20, 1, false)), new LineRoute(10, 50, 25, 30, 50).pieces(SOLID));
  }

  @Test
  @DisplayName("A line to another row bends once, down or up, with no gap and no overlap")
  void bends() {
    final Set<List<Integer>> down = pixels(new LineRoute(10, 50, 25, 30, 60).pieces(SOLID));
    final Set<List<Integer>> up = pixels(new LineRoute(10, 60, 25, 30, 50).pieces(SOLID));
    assertEquals(20 + 10, down.size());
    assertEquals(20 + 10, up.size());
    assertTrue(down.containsAll(List.of(List.of(10, 50), List.of(25, 55), List.of(29, 60))));
    assertTrue(up.containsAll(List.of(List.of(10, 60), List.of(25, 55), List.of(29, 50))));
  }

  @Test
  @DisplayName("A thicker line keeps the thinner one in its middle")
  void edge() {
    final LineRoute route = new LineRoute(10, 50, 25, 30, 60);
    assertTrue(
        pixels(route.pieces(SkillStroke.solid(3, -1))).containsAll(pixels(route.pieces(SOLID))));
  }

  @Test
  @DisplayName("Dashes keep their rhythm along a straight line")
  void dashes() {
    assertEquals(
        List.of(
            new Piece(0, 5, 3, 1, false),
            new Piece(5, 5, 3, 1, false),
            new Piece(10, 5, 2, 1, false)),
        new LineRoute(0, 5, 6, 12, 5).pieces(DASHED));
  }

  @Test
  @DisplayName("Dashes keep their rhythm around a bend, whichever way it goes")
  void dashesBend() {
    for (final int toY : new int[] {17, -7}) {
      final List<Piece> pieces = new LineRoute(0, 5, 7, 14, toY).pieces(DASHED);
      final Set<List<Integer>> drawn = pixels(pieces);
      int walked = 0;
      for (int x = 0; x < 7; x++, walked++) {
        assertEquals(walked % 5 < 3, drawn.contains(List.of(x, 5)));
      }
      final int step = Integer.signum(toY - 5);
      for (int y = 5; y != toY + step; y += step, walked++) {
        assertEquals(walked % 5 < 3, drawn.contains(List.of(7, y)));
      }
      for (int x = 8; x < 14; x++, walked++) {
        assertEquals(walked % 5 < 3, drawn.contains(List.of(x, toY)));
      }
    }
  }

  @Test
  @DisplayName(
      "In a tree the data check accepts, no line touches a skill or a line it does not join")
  void crossesNothing() {
    final SkillData data =
        TestData.oneBranch()
            .skill("root", 0, 1)
            .skill("top", 1, 0, "root")
            .skill("low", 1, 2, "root")
            .skill("far", 2, 1, "root", "top")
            .skill("last", 2, 3, "low")
            .build();
    assertEquals(List.of(), data.problems());
    final TabView view = ScreenData.view(ScreenData.TAB, data, Optional.empty());
    final SkillLayout layout = ScreenData.layout(view, 427, 240);
    final List<SkillSpot> spots = SkillSpot.of(view, layout, 0);
    final Map<Identifier, SkillSpot> byId =
        spots.stream().collect(Collectors.toMap(spot -> spot.skill().id(), Function.identity()));
    final Map<Set<Identifier>, Set<List<Integer>>> lines = new HashMap<>();
    for (final SkillSpot to : spots) {
      for (final Identifier need : to.skill().skill().requires()) {
        final SkillSpot from = byId.get(need);
        final Set<List<Integer>> line =
            pixels(LineRoute.between(from, to, layout, 0).pieces(SkillStroke.solid(3, -1)));
        lines.put(Set.of(need, to.skill().id()), line);
        spots.forEach(
            spot ->
                assertTrue(
                    line.stream().noneMatch(at -> spot.contains(at.get(0), at.get(1))),
                    () -> need + " to " + to.skill().id() + " crosses " + spot.skill().id()));
      }
    }
    lines.forEach(
        (ends, line) ->
            lines.forEach(
                (otherEnds, other) ->
                    assertTrue(
                        !Collections.disjoint(ends, otherEnds) || Collections.disjoint(line, other),
                        () -> ends + " crosses " + otherEnds)));
  }

  private static Set<List<Integer>> pixels(final List<Piece> pieces) {
    final Set<List<Integer>> pixels = new HashSet<>();
    for (final Piece piece : pieces) {
      for (int x = piece.x(); x < piece.x() + piece.width(); x++) {
        for (int y = piece.y(); y < piece.y() + piece.height(); y++) {
          assertTrue(pixels.add(List.of(x, y)), "Two pieces overlap");
        }
      }
    }
    return pixels;
  }
}
