package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class PageTurner {

  @Nullable private Identifier last;

  public Optional<SkillPool> current(final List<SkillPool> pages) {
    return pages.stream()
        .filter(page -> page.id().equals(last))
        .findFirst()
        .or(() -> pages.stream().findFirst());
  }

  public void used(final SkillPool page) {
    last = page.id();
  }

  void next(final List<SkillPool> pages) {
    if (pages.size() > 1) {
      current(pages).ifPresent(page -> used(pages.get((pages.indexOf(page) + 1) % pages.size())));
    }
  }

  public void reset() {
    last = null;
  }
}
