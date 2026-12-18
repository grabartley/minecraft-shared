package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;

public record StatChange(Op op, double value) {

  public enum Op {
    SET("set"),
    MULTIPLY("multiply"),
    ADD("add");

    private final String key;

    Op(final String key) {
      this.key = key;
    }

    public String key() {
      return key;
    }
  }

  public static final Codec<StatChange> CODEC =
      Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
          .comapFlatMap(StatChange::decode, change -> Map.of(change.op().key(), change.value()));

  public static StatChange set(final double value) {
    return new StatChange(Op.SET, value);
  }

  public static StatChange multiply(final double value) {
    return new StatChange(Op.MULTIPLY, value);
  }

  public static StatChange add(final double value) {
    return new StatChange(Op.ADD, value);
  }

  private static DataResult<StatChange> decode(final Map<String, Double> fields) {
    if (fields.size() != 1) {
      return DataResult.error(() -> "A stat change names exactly one of set, multiply or add");
    }
    final Map.Entry<String, Double> only = fields.entrySet().iterator().next();
    for (final Op op : Op.values()) {
      if (op.key().equals(only.getKey())) {
        return DataResult.success(new StatChange(op, only.getValue()));
      }
    }
    return DataResult.error(() -> "Unknown stat change " + only.getKey());
  }
}
