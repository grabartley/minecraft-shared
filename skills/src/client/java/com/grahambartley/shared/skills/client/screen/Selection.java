package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class Selection {

  private final Set<Integer> held = new HashSet<>();
  private Optional<Target> kept = Optional.empty();
  private boolean byMouse = true;

  void open(final boolean mouse, final Collection<Integer> keysDown) {
    byMouse = mouse;
    held.clear();
    held.addAll(keysDown);
  }

  boolean byMouse() {
    return byMouse;
  }

  void useMouse() {
    byMouse = true;
  }

  void useKeys() {
    byMouse = false;
  }

  boolean press(final int key) {
    return held.add(key);
  }

  void release(final int key) {
    held.remove(key);
  }

  void keep(final Optional<Target> selected) {
    kept = selected;
  }

  void keepAcrossTabs(final Optional<Target> selected) {
    kept = selected.filter(target -> !(target instanceof Target.OfTab));
  }

  Optional<Target> start(final List<Target> targets, final SkillTab open) {
    final Optional<Target> before = kept;
    kept = Optional.empty();
    if (byMouse) {
      return Optional.empty();
    }
    return before
        .filter(targets::contains)
        .or(() -> Optional.<Target>of(new Target.OfTab(open)).filter(targets::contains))
        .or(() -> targets.stream().findFirst());
  }
}
