package com.grahambartley.shared.config.value;

import com.grahambartley.shared.config.api.ConfigValues;
import java.util.function.Function;
import java.util.function.Supplier;

public final class DerivedValues<R> implements Supplier<R> {

  private final Supplier<ConfigValues> values;
  private final Function<ConfigValues, R> build;
  private volatile Built<R> last;

  public DerivedValues(final Supplier<ConfigValues> values, final Function<ConfigValues, R> build) {
    this.values = values;
    this.build = build;
  }

  @Override
  public R get() {
    final ConfigValues now = values.get();
    final Built<R> known = last;
    if (known != null && known.from() == now) {
      return known.result();
    }
    final R result = known != null && known.from().equals(now) ? known.result() : build.apply(now);
    last = new Built<>(now, result);
    return result;
  }

  private record Built<R>(ConfigValues from, R result) {}
}
