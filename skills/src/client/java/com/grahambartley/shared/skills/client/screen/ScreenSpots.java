package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.util.Identifier;

record ScreenSpots(
    List<SkillTab> tabs,
    SkillLayout layout,
    TabRow tabRow,
    boolean hasBar,
    List<SkillSpot> skills) {

  Optional<Target> at(final double x, final double y) {
    final OptionalInt tab = tabs.size() > 1 ? tabRow.at(x, y) : OptionalInt.empty();
    if (tab.isPresent()) {
      return Optional.of(new Target.OfTab(tabs.get(tab.getAsInt())));
    }
    final OptionalInt slot = slotAt(x, y);
    if (slot.isPresent()) {
      return Optional.of(new Target.OfSlot(slot.getAsInt()));
    }
    return layout.inView(y)
        ? skills.stream()
            .filter(spot -> spot.contains(x, y))
            .findFirst()
            .map(spot -> new Target.OfSkill(spot.skill().id()))
        : Optional.empty();
  }

  OptionalInt slotAt(final double x, final double y) {
    return hasBar ? PowerBarRow.in(layout).at(x, y) : OptionalInt.empty();
  }

  List<Target> inOrder() {
    final List<Target> targets = new ArrayList<>();
    if (tabs.size() > 1) {
      tabs.forEach(tab -> targets.add(new Target.OfTab(tab)));
    }
    skills.forEach(spot -> targets.add(new Target.OfSkill(spot.skill().id())));
    if (hasBar) {
      PowerBar.IN_ORDER.forEach(slot -> targets.add(new Target.OfSlot(slot)));
    }
    return targets;
  }

  Optional<Box> box(final Target target) {
    return switch (target) {
      case Target.OfTab(final SkillTab tab) ->
          Optional.of(tabs.indexOf(tab))
              .filter(index -> index >= 0 && tabs.size() > 1)
              .map(
                  index ->
                      new Box(
                          tabRow.lefts().get(index),
                          tabRow.y(),
                          tabRow.widths().get(index),
                          TabRow.HEIGHT));
      case Target.OfSkill(final Identifier id) ->
          skills.stream()
              .filter(spot -> spot.skill().id().equals(id))
              .findFirst()
              .map(spot -> new Box(spot.x(), spot.y(), spot.size(), spot.size()));
      case Target.OfSlot(final int slot) -> {
        final PowerBarRow row = PowerBarRow.in(layout);
        yield Optional.of(row)
            .filter(shown -> hasBar)
            .map(
                shown ->
                    new Box(shown.slotX(slot), shown.top(), PowerBarRow.SLOT, PowerBarRow.SLOT));
      }
    };
  }

  boolean isShown(final Target target) {
    return !(target instanceof Target.OfSkill)
        || box(target)
            .filter(box -> box.y() + box.height() > layout.viewTop())
            .filter(box -> box.y() < layout.viewBottom())
            .isPresent();
  }

  record Box(int x, int y, int width, int height) {}
}
