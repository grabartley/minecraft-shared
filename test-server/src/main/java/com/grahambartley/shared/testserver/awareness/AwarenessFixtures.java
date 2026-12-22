package com.grahambartley.shared.testserver.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.AwarenessEvents;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.Crossing;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.testserver.config.ConfigFixtures;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.ModInitializer;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class AwarenessFixtures implements ModInitializer {

  public static final FallRule FALL = FallRule.of(40, 10.0);
  public static final TagKey<Block> SEE_THROUGH =
      TagKey.of(RegistryKeys.BLOCK, Identifier.of(ConfigFixtures.MOD_ID, "see_through"));

  private static final Map<UUID, List<Crossing>> CROSSINGS = new ConcurrentHashMap<>();
  private static final AtomicBoolean SWITCHED_ON = new AtomicBoolean(true);
  private static final List<Removal> REMOVALS = Collections.synchronizedList(new ArrayList<>());

  private static AwarenessChannel shown;
  private static AwarenessChannel hidden;
  private static AwarenessChannel switchable;

  public static AwarenessChannel shown() {
    return shown;
  }

  public static AwarenessChannel hidden() {
    return hidden;
  }

  public static AwarenessChannel switchable() {
    return switchable;
  }

  public static void switchIndicators(final boolean on) {
    SWITCHED_ON.set(on);
  }

  public static List<Crossing> crossings(final ServerPlayerEntity player) {
    return List.copyOf(CROSSINGS.getOrDefault(player.getUuid(), List.of()));
  }

  public static List<Removal> removals() {
    synchronized (REMOVALS) {
      return List.copyOf(REMOVALS);
    }
  }

  public static void clearRemovals() {
    REMOVALS.clear();
  }

  @Override
  public void onInitialize() {
    shown =
        AwarenessChannel.builder(Identifier.of(ConfigFixtures.MOD_ID, "watchers"), FALL)
            .seeThrough(SEE_THROUGH)
            .blocksSight(AwarenessFixtures::webInTheWay)
            .register();
    hidden =
        AwarenessChannel.builder(Identifier.of(ConfigFixtures.MOD_ID, "hidden_watchers"), FALL)
            .indicators(server -> false)
            .register();
    switchable =
        AwarenessChannel.builder(Identifier.of(ConfigFixtures.MOD_ID, "switchable_watchers"), FALL)
            .indicators(server -> SWITCHED_ON.get())
            .register();
    AwarenessEvents.NOTICED.register(
        (channel, watcher, player) -> record(player, Crossing.NOTICED));
    AwarenessEvents.HALF_WAY.register(
        (channel, watcher, player) -> record(player, Crossing.HALF_WAY));
    AwarenessEvents.ALERTED.register(
        (channel, watcher, player) -> record(player, Crossing.ALERTED));
    AwarenessEvents.WATCHER_REMOVED.register(
        watcher -> REMOVALS.add(new Removal(watcher, !shown.playersOf(watcher).isEmpty())));
  }

  private static boolean webInTheWay(final World world, final Vec3d from, final Vec3d to) {
    return BlockView.raycast(
        from,
        to,
        world,
        (view, pos) -> view.getBlockState(pos).isOf(Blocks.COBWEB) ? Boolean.TRUE : null,
        view -> Boolean.FALSE);
  }

  private static void record(final ServerPlayerEntity player, final Crossing crossing) {
    CROSSINGS
        .computeIfAbsent(
            player.getUuid(), unused -> Collections.synchronizedList(new ArrayList<>()))
        .add(crossing);
  }

  public record Removal(Watcher watcher, boolean stillTracked) {}
}
