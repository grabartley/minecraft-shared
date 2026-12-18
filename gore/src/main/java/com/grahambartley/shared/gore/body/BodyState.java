package com.grahambartley.shared.gore.body;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record BodyState(Map<BodyPart, LostPart> parts, long lastCutAt, Gash gash) {

  public static final long NEVER = Long.MIN_VALUE / 2;

  public static final BodyState WHOLE = new BodyState(Map.of(), NEVER);

  public static final Codec<BodyState> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.unboundedMap(BodyPart.CODEC, LostPart.CODEC)
                          .optionalFieldOf("parts", Map.of())
                          .forGetter(BodyState::parts),
                      Codec.LONG
                          .optionalFieldOf("last_cut_at", NEVER)
                          .forGetter(BodyState::lastCutAt),
                      Gash.CODEC.optionalFieldOf("gash", Gash.NONE).forGetter(BodyState::gash))
                  .apply(instance, BodyState::new));

  public static final PacketCodec<ByteBuf, BodyState> PACKET_CODEC =
      PacketCodec.tuple(
          PacketCodecs.map(
              size -> new EnumMap<>(BodyPart.class), BodyPart.PACKET_CODEC, LostPart.PACKET_CODEC),
          BodyState::parts,
          PacketCodecs.VAR_LONG,
          BodyState::lastCutAt,
          Gash.PACKET_CODEC,
          BodyState::gash,
          BodyState::new);

  public BodyState {
    parts =
        parts.entrySet().stream()
            .filter(entry -> entry.getValue().condition() != LimbCondition.WHOLE)
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  public BodyState(final Map<BodyPart, LostPart> parts, final long lastCutAt) {
    this(parts, lastCutAt, Gash.NONE);
  }

  public LimbCondition condition(final BodyPart part) {
    final LostPart lost = parts.get(part);
    return lost == null ? LimbCondition.WHOLE : lost.condition();
  }

  public boolean missing(final BodyPart part) {
    return condition(part) == LimbCondition.MISSING;
  }

  public boolean replaced(final BodyPart part) {
    return condition(part) == LimbCondition.REPLACED;
  }

  public boolean cutRecently(final long now, final long cooldownTicks) {
    return now - lastCutAt < cooldownTicks;
  }

  public BodyState cut(final BodyPart part, final long now, final int bleedTicks) {
    final Map<BodyPart, LostPart> next = new EnumMap<>(BodyPart.class);
    next.putAll(parts);
    next.put(part, LostPart.missing(now, bleedTicks));
    return new BodyState(next, now, gash);
  }

  public BodyState fit(final BodyPart part, final long now) {
    return with(part, LostPart.replaced(now));
  }

  public BodyState takeOff(final BodyPart part, final long now) {
    return with(part, LostPart.missing(now, 0));
  }

  public BodyState heal(final BodyPart part) {
    return with(part, new LostPart(LimbCondition.WHOLE, lastCutAt, 0, Optional.empty()));
  }

  private BodyState with(final BodyPart part, final LostPart lost) {
    final Map<BodyPart, LostPart> next = new EnumMap<>(BodyPart.class);
    next.putAll(parts);
    next.put(part, lost);
    return new BodyState(next, lastCutAt, gash);
  }

  public List<BodyPart> openWounds(final long now) {
    return Arrays.stream(BodyPart.values())
        .filter(part -> parts.containsKey(part) && parts.get(part).bleeding(now))
        .toList();
  }

  public Optional<BodyPart> newestCut() {
    return Arrays.stream(BodyPart.values())
        .filter(part -> missing(part) && parts.get(part).lostAt() == lastCutAt)
        .findFirst();
  }

  public boolean bleeding(final long now) {
    return gash.bleeding(now) || parts.values().stream().anyMatch(lost -> lost.bleeding(now));
  }

  public boolean gashed(final long now) {
    return gash.bleeding(now);
  }

  public long pulseFrom() {
    return Math.max(lastCutAt, gash.openedAt());
  }

  public BodyState gash(final long now, final int ticks) {
    return new BodyState(parts, lastCutAt, Gash.open(now, ticks));
  }

  public BodyState closeGash(final long now) {
    return gashed(now) ? new BodyState(parts, lastCutAt, gash.closed(now)) : this;
  }

  public BodyState withParts(final Map<BodyPart, LostPart> next) {
    return new BodyState(next, lastCutAt, gash);
  }

  public BodyState closeWounds(final long now) {
    if (!bleeding(now)) {
      return this;
    }
    final Map<BodyPart, LostPart> next = new EnumMap<>(BodyPart.class);
    parts.forEach((part, lost) -> next.put(part, lost.closed(now)));
    return new BodyState(next, lastCutAt, gash.closed(now));
  }

  public BodyState afterDeath() {
    return new BodyState(
        parts.entrySet().stream()
            .filter(entry -> entry.getValue().condition() == LimbCondition.REPLACED)
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)),
        NEVER);
  }

  public Set<BodyPart> missingParts() {
    return Arrays.stream(BodyPart.values())
        .filter(this::missing)
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(BodyPart.class)));
  }

  public Set<BodyPart> replacedParts() {
    return Arrays.stream(BodyPart.values())
        .filter(this::replaced)
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(BodyPart.class)));
  }

  public boolean legLost() {
    return missing(BodyPart.RIGHT_LEG) || missing(BodyPart.LEFT_LEG);
  }

  public int limbsLost() {
    return (int) BodyPart.limbs().stream().filter(this::missing).count();
  }

  public boolean whole() {
    return parts.isEmpty();
  }
}
