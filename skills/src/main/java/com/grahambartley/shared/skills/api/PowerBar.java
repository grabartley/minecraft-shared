package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class PowerBar {

  public static final int SLOTS = 5;
  public static final PowerBar EMPTY =
      new PowerBar(Collections.nCopies(SLOTS, Optional.<Identifier>empty()));

  public static final Codec<PowerBar> CODEC =
      Codec.STRING.listOf().xmap(PowerBar::read, PowerBar::write);

  private final List<Optional<Identifier>> slots;

  private PowerBar(final List<Optional<Identifier>> slots) {
    this.slots = List.copyOf(slots);
  }

  public List<Optional<Identifier>> slots() {
    return slots;
  }

  public Optional<Identifier> get(final int slot) {
    return slots.get(slot);
  }

  public PowerBar with(final int slot, final Identifier skill) {
    return replace(slot, Optional.of(skill));
  }

  public PowerBar cleared(final int slot) {
    return replace(slot, Optional.empty());
  }

  public PowerBar without(final Identifier skill) {
    return new PowerBar(slots.stream().map(held -> held.filter(id -> !id.equals(skill))).toList());
  }

  private PowerBar replace(final int slot, final Optional<Identifier> skill) {
    final List<Optional<Identifier>> next = new ArrayList<>(slots);
    next.set(slot, skill);
    return new PowerBar(next);
  }

  private static PowerBar read(final List<String> saved) {
    final List<Optional<Identifier>> slots = new ArrayList<>();
    for (int slot = 0; slot < SLOTS; slot++) {
      final String id = slot < saved.size() ? saved.get(slot) : "";
      slots.add(id.isEmpty() ? Optional.empty() : Optional.ofNullable(Identifier.tryParse(id)));
    }
    return new PowerBar(slots);
  }

  private List<String> write() {
    return slots.stream().map(slot -> slot.map(Identifier::toString).orElse("")).toList();
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof final PowerBar bar && slots.equals(bar.slots);
  }

  @Override
  public int hashCode() {
    return slots.hashCode();
  }

  @Override
  public String toString() {
    return write().toString();
  }
}
