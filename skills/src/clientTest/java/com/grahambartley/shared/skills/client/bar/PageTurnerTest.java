package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PageTurnerTest {

  private static final SkillPool ONE = pool("one");
  private static final SkillPool TWO = pool("two");
  private static final List<SkillPool> BOTH = List.of(ONE, TWO);

  private final PageTurner pages = new PageTurner();

  @Test
  @DisplayName("the first page shows first, and turning goes round")
  void goesRound() {
    assertEquals(Optional.of(ONE), pages.current(BOTH));
    pages.next(BOTH);
    assertEquals(Optional.of(TWO), pages.current(BOTH));
    pages.next(BOTH);
    assertEquals(Optional.of(ONE), pages.current(BOTH));
  }

  @Test
  @DisplayName("with one page or none, turning changes nothing")
  void onePage() {
    pages.next(List.of(ONE));
    assertEquals(Optional.of(ONE), pages.current(List.of(ONE)));
    pages.next(List.of());
    assertEquals(Optional.empty(), pages.current(List.of()));
  }

  @Test
  @DisplayName("the last page is kept while it is away, and forgotten on leaving")
  void keepsThePage() {
    pages.next(BOTH);
    assertEquals(Optional.of(ONE), pages.current(List.of(ONE)));
    pages.next(List.of(ONE));
    assertEquals(Optional.of(TWO), pages.current(BOTH));
    pages.reset();
    assertEquals(Optional.of(ONE), pages.current(BOTH));
  }

  @Test
  @DisplayName("a page the player used stays when another opens before it")
  void keepsTheUsedPage() {
    pages.used(TWO);
    assertEquals(Optional.of(TWO), pages.current(List.of(TWO)));
    assertEquals(Optional.of(TWO), pages.current(BOTH));
  }

  private static SkillPool pool(final String name) {
    return SkillPool.builder(Identifier.of("page_turner_test", name), new PointCurve(10, 0.0))
        .register();
  }
}
