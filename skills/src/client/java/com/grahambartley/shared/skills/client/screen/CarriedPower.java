package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PowerBar;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.util.Identifier;

record CarriedPower(Identifier skill, OptionalInt from) {

  record BarChange(int slot, Optional<Identifier> skill) {}

  static CarriedPower ofSkill(final Identifier skill) {
    return new CarriedPower(skill, OptionalInt.empty());
  }

  static CarriedPower ofSlot(final Identifier skill, final int slot) {
    return new CarriedPower(skill, OptionalInt.of(slot));
  }

  boolean isFrom(final int slot) {
    return from.isPresent() && from.getAsInt() == slot;
  }

  Optional<BarChange> dropOn(final PowerBar bar, final int slot) {
    return bar.get(slot).filter(skill::equals).isPresent()
        ? Optional.empty()
        : Optional.of(new BarChange(slot, Optional.of(skill)));
  }

  Optional<BarChange> dropOff() {
    return from.isPresent()
        ? Optional.of(new BarChange(from.getAsInt(), Optional.empty()))
        : Optional.empty();
  }

  int firstSlot(final PowerBar bar) {
    return bar.slotOf(skill)
        .orElseGet(
            () ->
                PowerBar.IN_ORDER.stream()
                    .filter(slot -> bar.get(slot).isEmpty())
                    .findFirst()
                    .orElse(0));
  }
}
