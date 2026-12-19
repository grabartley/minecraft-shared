package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.Crossing;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class AwarenessChannel {

  private final Identifier id;
  private final Optional<TagKey<Block>> seeThrough;
  private final Predicate<MinecraftServer> indicators;
  private final PairTable<Watcher> table;

  private AwarenessChannel(final Builder builder) {
    this.id = builder.id;
    this.seeThrough = Optional.ofNullable(builder.seeThrough);
    this.indicators = builder.indicators;
    this.table = new PairTable<>(builder.fall);
  }

  public static Builder builder(final Identifier id, final FallRule fall) {
    return new Builder(id, fall);
  }

  public Identifier id() {
    return id;
  }

  public FallRule fall() {
    return table.fall();
  }

  public Optional<TagKey<Block>> seeThrough() {
    return seeThrough;
  }

  public boolean indicatorsOn(final MinecraftServer server) {
    return indicators.test(server);
  }

  public void add(final Watcher watcher, final ServerPlayerEntity player, final double amount) {
    fire(watcher, player, table.add(watcher, player.getUuid(), amount, now(player)));
  }

  public void set(final Watcher watcher, final ServerPlayerEntity player, final double value) {
    fire(watcher, player, table.set(watcher, player.getUuid(), value, now(player)));
  }

  public void hold(final Watcher watcher, final ServerPlayerEntity player, final long ticks) {
    fire(watcher, player, table.hold(watcher, player.getUuid(), ticks, now(player)));
  }

  public void holdUntilReleased(final Watcher watcher, final ServerPlayerEntity player) {
    fire(watcher, player, table.holdUntilReleased(watcher, player.getUuid(), now(player)));
  }

  public void release(final Watcher watcher, final ServerPlayerEntity player) {
    table.release(watcher, player.getUuid());
  }

  public void clear(final Watcher watcher) {
    table.clear(watcher);
  }

  public void clear(final Watcher watcher, final ServerPlayerEntity player) {
    table.clear(watcher, player.getUuid());
  }

  public double value(final Watcher watcher, final ServerPlayerEntity player) {
    return table.value(watcher, player.getUuid());
  }

  public AwarenessState state(final Watcher watcher, final ServerPlayerEntity player) {
    return table.state(watcher, player.getUuid(), now(player));
  }

  public boolean held(final Watcher watcher, final ServerPlayerEntity player) {
    return table.held(watcher, player.getUuid(), now(player));
  }

  public double highest(
      final Collection<? extends Watcher> watchers, final ServerPlayerEntity player) {
    return table.highest(watchers, player.getUuid());
  }

  public PairTable<Watcher> table() {
    return table;
  }

  private void fire(
      final Watcher watcher, final ServerPlayerEntity player, final Set<Crossing> crossed) {
    for (final Crossing crossing : crossed) {
      AwarenessEvents.of(crossing).invoker().onCrossed(this, watcher, player);
    }
  }

  private static long now(final ServerPlayerEntity player) {
    return player.getServer().getTicks();
  }

  public static final class Builder {

    private final Identifier id;
    private final FallRule fall;
    private TagKey<Block> seeThrough;
    private Predicate<MinecraftServer> indicators = server -> true;

    private Builder(final Identifier id, final FallRule fall) {
      this.id = Objects.requireNonNull(id, "id");
      this.fall = Objects.requireNonNull(fall, "fall");
    }

    public Builder seeThrough(final TagKey<Block> tag) {
      this.seeThrough = Objects.requireNonNull(tag, "tag");
      return this;
    }

    public Builder indicators(final Predicate<MinecraftServer> switchOn) {
      this.indicators = Objects.requireNonNull(switchOn, "switchOn");
      return this;
    }

    public AwarenessChannel register() {
      return AwarenessChannels.register(new AwarenessChannel(this));
    }
  }
}
