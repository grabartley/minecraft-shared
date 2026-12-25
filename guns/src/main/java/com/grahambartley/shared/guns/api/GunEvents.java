package com.grahambartley.shared.guns.api;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class GunEvents {

  public record Shot(
      LivingEntity shooter,
      Hand hand,
      ItemStack gun,
      ItemStack round,
      @Nullable Entity projectile,
      double heardAt,
      boolean tracer,
      GunStats stats) {

    public Shot(
        final LivingEntity shooter,
        final Hand hand,
        final ItemStack gun,
        final ItemStack round,
        @Nullable final Entity projectile,
        final double heardAt) {
      this(shooter, hand, gun, round, projectile, heardAt, false);
    }

    public Shot(
        final LivingEntity shooter,
        final Hand hand,
        final ItemStack gun,
        final ItemStack round,
        @Nullable final Entity projectile,
        final double heardAt,
        final boolean tracer) {
      this(
          shooter,
          hand,
          gun,
          round,
          projectile,
          heardAt,
          tracer,
          GunStats.DEFAULTS.with(GunStat.HEARD_AT, heardAt));
    }
  }

  public record Launch(
      LivingEntity shooter, Hand hand, ItemStack gun, ItemStack round, GunStats stats) {}

  public record Hit(
      LivingEntity shooter,
      Entity target,
      Entity bullet,
      Vec3d at,
      ItemStack gun,
      ItemStack round,
      int pellets,
      boolean knocked,
      double limbChance) {}

  public record Beam(
      LivingEntity holder,
      Hand hand,
      ItemStack gun,
      Vec3d from,
      Vec3d to,
      @Nullable Entity target,
      List<LivingEntity> watchers) {}

  public record Light(
      LivingEntity holder,
      Hand hand,
      ItemStack gun,
      Vec3d from,
      Vec3d to,
      @Nullable BlockPos block,
      List<LivingEntity> lit) {}

  public record BlockHit(
      LivingEntity shooter, BlockHitResult hit, Vec3d from, ItemStack gun, ItemStack round) {}

  public record Tracer(
      LivingEntity shooter, ItemStack gun, ItemStack round, Vec3d from, Vec3d to) {}

  @FunctionalInterface
  public interface Fired {
    void fired(Shot shot);
  }

  @FunctionalInterface
  public interface Launching {
    Optional<ProjectileEntity> launched(Launch launch);
  }

  @FunctionalInterface
  public interface Hitting {
    double damage(Hit hit, double damage);
  }

  @FunctionalInterface
  public interface Cued {
    void cued(LivingEntity holder, Hand hand, String action);
  }

  @FunctionalInterface
  public interface Stats {
    GunStats modify(LivingEntity holder, ItemStack gun, GunStats stats);
  }

  @FunctionalInterface
  public interface WornSupplies {
    List<ItemStack> worn(PlayerEntity player);
  }

  @FunctionalInterface
  public interface IdleInteract {
    void interacted(PlayerEntity player, ItemStack gun);
  }

  @FunctionalInterface
  public interface ModRefused {
    void refused(PlayerEntity player, ItemStack gun, ItemStack mod, Text reason);
  }

  @FunctionalInterface
  public interface Subdued {
    void subdued(LivingEntity target, DamageSource source);
  }

  @FunctionalInterface
  public interface Beaming {
    void shone(Beam beam);
  }

  @FunctionalInterface
  public interface Lighting {
    void lit(Light light);
  }

  @FunctionalInterface
  public interface HittingBlock {
    void stopped(BlockHit hit);
  }

  @FunctionalInterface
  public interface Tracing {
    void flew(Tracer tracer);
  }

  public enum Handling {
    RELOAD,
    CLEAR,
    CLEAN,
    INSPECT,
    BASH,
    SWITCH_LIGHT,
    FIT_MOD
  }

  @FunctionalInterface
  public interface MayHandle {
    boolean mayHandle(LivingEntity holder, ItemStack gun, Handling handling);
  }

  public static final String SHOT = "shot";
  public static final String MISFIRE = "misfire";
  public static final String JAM = "jam";
  public static final String CLEAR = "clear";
  public static final String CLEAN = "clean";
  public static final String INSPECT = "inspect";
  public static final String BASH = "bash";

  public static final Event<Fired> FIRED =
      EventFactory.createArrayBacked(
          Fired.class,
          listeners ->
              shot -> {
                for (final Fired listener : listeners) {
                  listener.fired(shot);
                }
              });

  public static final Event<Launching> LAUNCH =
      EventFactory.createArrayBacked(
          Launching.class,
          listeners ->
              launch -> {
                for (final Launching listener : listeners) {
                  final Optional<ProjectileEntity> launched = listener.launched(launch);
                  if (launched.isPresent()) {
                    return launched;
                  }
                }
                return Optional.empty();
              });

  public static final Event<Hitting> HIT =
      EventFactory.createArrayBacked(
          Hitting.class,
          listeners ->
              (hit, damage) -> {
                double dealt = damage;
                for (final Hitting listener : listeners) {
                  dealt = listener.damage(hit, dealt);
                }
                return dealt;
              });

  public static final Event<Cued> CUE =
      EventFactory.createArrayBacked(
          Cued.class,
          listeners ->
              (holder, hand, action) -> {
                for (final Cued listener : listeners) {
                  listener.cued(holder, hand, action);
                }
              });

  public static final Event<Stats> STATS =
      EventFactory.createArrayBacked(
          Stats.class,
          listeners ->
              (holder, gun, stats) -> {
                GunStats modified = stats;
                for (final Stats listener : listeners) {
                  modified = listener.modify(holder, gun, modified);
                }
                return modified;
              });

  public static final Event<WornSupplies> WORN_SUPPLIES =
      EventFactory.createArrayBacked(
          WornSupplies.class,
          listeners ->
              player ->
                  Arrays.stream(listeners)
                      .map(listener -> listener.worn(player))
                      .flatMap(List::stream)
                      .toList());

  public static final Event<IdleInteract> IDLE_INTERACT =
      EventFactory.createArrayBacked(
          IdleInteract.class,
          listeners ->
              (player, gun) -> {
                for (final IdleInteract listener : listeners) {
                  listener.interacted(player, gun);
                }
              });

  public static final Event<ModRefused> MOD_REFUSED =
      EventFactory.createArrayBacked(
          ModRefused.class,
          listeners ->
              (player, gun, mod, reason) -> {
                for (final ModRefused listener : listeners) {
                  listener.refused(player, gun, mod, reason);
                }
              });

  public static final Event<Subdued> SUBDUED =
      EventFactory.createArrayBacked(
          Subdued.class,
          listeners ->
              (target, source) -> {
                for (final Subdued listener : listeners) {
                  listener.subdued(target, source);
                }
              });

  public static final Event<Beaming> BEAM =
      EventFactory.createArrayBacked(
          Beaming.class,
          listeners ->
              beam -> {
                for (final Beaming listener : listeners) {
                  listener.shone(beam);
                }
              });

  public static final Event<Lighting> LIGHT =
      EventFactory.createArrayBacked(
          Lighting.class,
          listeners ->
              light -> {
                for (final Lighting listener : listeners) {
                  listener.lit(light);
                }
              });

  public static final Event<HittingBlock> BLOCK_HIT =
      EventFactory.createArrayBacked(
          HittingBlock.class,
          listeners ->
              hit -> {
                for (final HittingBlock listener : listeners) {
                  listener.stopped(hit);
                }
              });

  public static final Event<Tracing> TRACER =
      EventFactory.createArrayBacked(
          Tracing.class,
          listeners ->
              tracer -> {
                for (final Tracing listener : listeners) {
                  listener.flew(tracer);
                }
              });

  public static final Event<MayHandle> MAY_HANDLE =
      EventFactory.createArrayBacked(
          MayHandle.class,
          listeners ->
              (holder, gun, handling) -> {
                for (final MayHandle listener : listeners) {
                  if (!listener.mayHandle(holder, gun, handling)) {
                    return false;
                  }
                }
                return true;
              });

  private GunEvents() {}
}
