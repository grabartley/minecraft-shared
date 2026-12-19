package com.grahambartley.shared.config.network;

import java.util.List;
import net.minecraft.util.Identifier;

public sealed interface WireValue {

  record Flag(boolean value) implements WireValue {}

  record Whole(int value) implements WireValue {}

  record Fraction(double value) implements WireValue {}

  record Word(String value) implements WireValue {}

  record Ids(List<Identifier> value) implements WireValue {

    public Ids {
      value = List.copyOf(value);
    }
  }
}
