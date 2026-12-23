package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Identifier;

public final class PowerEffectType<E extends PowerEffect> {

  private static final Map<Identifier, PowerEffectType<?>> TYPES = new ConcurrentHashMap<>();

  static final Codec<PowerEffect> EFFECT_CODEC =
      Identifier.CODEC
          .<PowerEffectType<?>>comapFlatMap(PowerEffectType::known, PowerEffectType::id)
          .dispatch(PowerEffect::type, PowerEffectType::codec);

  private final Identifier id;
  private final MapCodec<E> codec;

  private PowerEffectType(final Identifier id, final MapCodec<E> codec) {
    this.id = Objects.requireNonNull(id, "id");
    this.codec = Objects.requireNonNull(codec, "codec");
  }

  public static <E extends PowerEffect> PowerEffectType<E> register(
      final Identifier id, final MapCodec<E> codec) {
    final PowerEffectType<E> type = new PowerEffectType<>(id, codec);
    if (TYPES.putIfAbsent(id, type) != null) {
      throw new IllegalStateException("Power effect " + id + " is already registered");
    }
    return type;
  }

  public static Optional<PowerEffectType<?>> find(final Identifier id) {
    return Optional.ofNullable(TYPES.get(id));
  }

  public Identifier id() {
    return id;
  }

  public MapCodec<E> codec() {
    return codec;
  }

  @Override
  public String toString() {
    return id.toString();
  }

  private static DataResult<PowerEffectType<?>> known(final Identifier id) {
    return find(id)
        .<DataResult<PowerEffectType<?>>>map(DataResult::success)
        .orElseGet(() -> DataResult.error(() -> "Unknown power effect " + id));
  }
}
