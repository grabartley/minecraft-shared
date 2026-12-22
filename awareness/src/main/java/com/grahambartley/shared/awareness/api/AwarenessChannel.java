package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.ChannelTables;
import com.grahambartley.shared.awareness.level.AwarenessLevel;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.Crossing;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import com.grahambartley.shared.awareness.sight.SightBlocker;
import com.grahambartley.shared.awareness.sight.SightLine;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class AwarenessChannel {

  public static final double MAX = AwarenessLevel.MAX;
  public static final double HALF = AwarenessLevel.HALF;
  public static final long ALERT_HOLD_TICKS = 200L;
  public static final int SCAN_INTERVAL_TICKS = 2;

  private final Identifier id;
  private final Optional<TagKey<Block>> seeThrough;
  private final SightBlocker blocker;
  private final Predicate<MinecraftServer> indicators;
  private final PairTable<Watcher> table;

  private AwarenessChannel(final Builder builder) {
    this.id = builder.id;
    this.seeThrough = Optional.ofNullable(builder.seeThrough);
    this.blocker = builder.blocker;
    this.indicators = builder.indicators;
    this.table = new PairTable<>(builder.fall);
  }

  public static Builder builder(final Identifier id, final FallRule fall) {
    return new Builder(id, fall);
  }

  public Identifier id() {
    return id;
  }

  public boolean clearLine(final World world, final Vec3d from, final Vec3d to) {
    return SightLine.clear(world, from, to, seeThrough) && !blocker.blocks(world, from, to);
  }

  public BlockHitResult castLine(final World world, final Vec3d from, final Vec3d to) {
    return SightLine.cast(world, from, to, seeThrough);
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

  public void alert(final Watcher watcher, final ServerPlayerEntity player) {
    hold(watcher, player, ALERT_HOLD_TICKS);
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

  public void saw(final Watcher watcher, final ServerPlayerEntity player, final Vec3d at) {
    table.saw(watcher, player.getUuid(), at, now(player));
    if (value(watcher, player) >= MAX) {
      hold(watcher, player, ALERT_HOLD_TICKS);
    }
  }

  public Optional<LastSighting> lastSighting(
      final Watcher watcher, final ServerPlayerEntity player) {
    return table
        .lastSighting(watcher, player.getUuid())
        .map(seen -> new LastSighting(seen.at(), seen.tick(), seen.value()));
  }

  public boolean inSight(final Watcher watcher, final ServerPlayerEntity player) {
    return lastSighting(watcher, player)
        .filter(seen -> now(player) - seen.tick() <= SCAN_INTERVAL_TICKS)
        .isPresent();
  }

  public boolean searches(final Watcher watcher, final ServerPlayerEntity player) {
    return value(watcher, player) > 0.0
        && !inSight(watcher, player)
        && lastSighting(watcher, player).filter(seen -> seen.value() >= HALF).isPresent();
  }

  public boolean searchesAnyone(final Watcher watcher, final ServerWorld world) {
    return playersIn(watcher, world).stream().anyMatch(player -> searches(watcher, player));
  }

  public List<ServerPlayerEntity> playersIn(final Watcher watcher, final ServerWorld world) {
    return playersOf(watcher).stream().flatMap(id -> onlineIn(world, id).stream()).toList();
  }

  static Optional<ServerPlayerEntity> onlineIn(final ServerWorld world, final UUID id) {
    final ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(id);
    return player != null && player.getWorld() == world ? Optional.of(player) : Optional.empty();
  }

  public Set<UUID> playersOf(final Watcher watcher) {
    return table.playersOf(watcher);
  }

  public void forgetUnalerted(final Watcher watcher) {
    table.clearBelow(watcher, MAX);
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
    private SightBlocker blocker = SightBlocker.NONE;
    private Predicate<MinecraftServer> indicators = server -> true;

    private Builder(final Identifier id, final FallRule fall) {
      this.id = Objects.requireNonNull(id, "id");
      this.fall = Objects.requireNonNull(fall, "fall");
    }

    public Builder seeThrough(final TagKey<Block> tag) {
      this.seeThrough = Objects.requireNonNull(tag, "tag");
      return this;
    }

    public Builder blocksSight(final SightBlocker rule) {
      this.blocker = Objects.requireNonNull(rule, "rule");
      return this;
    }

    public Builder indicators(final Predicate<MinecraftServer> switchOn) {
      this.indicators = Objects.requireNonNull(switchOn, "switchOn");
      return this;
    }

    public AwarenessChannel register() {
      final AwarenessChannel channel = AwarenessChannels.register(new AwarenessChannel(this));
      ChannelTables.add(channel.id, channel.table);
      return channel;
    }
  }
}
