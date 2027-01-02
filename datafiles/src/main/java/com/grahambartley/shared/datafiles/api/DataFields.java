package com.grahambartley.shared.datafiles.api;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;

public final class DataFields {

  private DataFields() {}

  public static <T> MapCodec<T> required(final String field, final Codec<T> codec) {
    return named(field, codec).fieldOf(field).mapResult(new NamesAMissingField<>(field));
  }

  public static <T> MapCodec<Optional<T>> optional(final String field, final Codec<T> codec) {
    return named(field, codec).optionalFieldOf(field);
  }

  public static <T> MapCodec<T> optional(
      final String field, final Codec<T> codec, final T otherwise) {
    return named(field, codec).optionalFieldOf(field, otherwise);
  }

  private static <T> Codec<T> named(final String field, final Codec<T> codec) {
    return Codec.of(
        codec,
        new Decoder<>() {
          @Override
          public <I> DataResult<Pair<T, I>> decode(final DynamicOps<I> ops, final I input) {
            return FieldPath.inside(field, () -> codec.decode(ops, input));
          }
        });
  }

  private record NamesAMissingField<T>(String field) implements MapCodec.ResultFunction<T> {

    @Override
    public <I> DataResult<T> apply(
        final DynamicOps<I> ops, final MapLike<I> input, final DataResult<T> read) {
      return input.get(field) == null ? FieldPath.missing(field) : read;
    }

    @Override
    public <I> RecordBuilder<I> coApply(
        final DynamicOps<I> ops, final T input, final RecordBuilder<I> written) {
      return written;
    }
  }
}
