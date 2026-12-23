package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.SkillsModule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.Identifier;

public final class ExtraData {

  public static final ExtraData EMPTY = new ExtraData(Map.of());

  public static final Codec<ExtraData> CODEC =
      Codec.unboundedMap(Identifier.CODEC, Codec.PASSTHROUGH)
          .xmap(ExtraData::new, extra -> extra.entries);

  static final Codec<ExtraData> SAVED_CODEC = CODEC.xmap(ExtraData::asNbt, extra -> extra);

  private final Map<Identifier, Dynamic<?>> entries;
  private final Map<DataKey<?>, Optional<?>> read = new ConcurrentHashMap<>();

  private ExtraData(final Map<Identifier, Dynamic<?>> entries) {
    this.entries = Map.copyOf(entries);
  }

  public Set<Identifier> ids() {
    return entries.keySet();
  }

  public boolean has(final DataKey<?> key) {
    return entries.containsKey(key.id());
  }

  @SuppressWarnings("unchecked")
  public <T> Optional<T> get(final DataKey<T> key) {
    if (!has(key)) {
      return Optional.empty();
    }
    return (Optional<T>) read.computeIfAbsent(key, this::parse);
  }

  public <T> ExtraData with(final DataKey<T> key, final T value) {
    final Map<Identifier, Dynamic<?>> next = new HashMap<>(entries);
    next.put(
        key.id(),
        new Dynamic<>(
            NbtOps.INSTANCE,
            key.codec()
                .encodeStart(NbtOps.INSTANCE, value)
                .getOrThrow(IllegalArgumentException::new)));
    return new ExtraData(next);
  }

  public ExtraData without(final DataKey<?> key) {
    final Map<Identifier, Dynamic<?>> next = new HashMap<>(entries);
    next.remove(key.id());
    return new ExtraData(next);
  }

  public ExtraData withMissingFrom(final ExtraData other) {
    final Map<Identifier, Dynamic<?>> next = new HashMap<>(other.entries);
    next.putAll(entries);
    return new ExtraData(next);
  }

  private Optional<?> parse(final DataKey<?> key) {
    return entries
        .get(key.id())
        .read(key.codec())
        .ifError(
            error -> SkillsModule.LOGGER.error("Could not read {}: {}", key.id(), error.message()))
        .result();
  }

  private ExtraData asNbt() {
    final Map<Identifier, Dynamic<?>> next = new HashMap<>();
    entries.forEach((id, value) -> next.put(id, value.convert(NbtOps.INSTANCE)));
    return new ExtraData(next);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof final ExtraData extra && entries.equals(extra.entries);
  }

  @Override
  public int hashCode() {
    return entries.hashCode();
  }

  @Override
  public String toString() {
    return entries.toString();
  }
}
