package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStats;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class GunEvents {

  public record Shot(
      LivingEntity shooter,
      Hand hand,
      ItemStack gun,
      ItemStack round,
      @Nullable Entity projectile,
      double heardAt) {}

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

  @FunctionalInterface
  public interface Fired {
    void fired(Shot shot);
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
    GunStats modify(LivingEntity holder, ItemStack gun, GunSpec spec, GunStats stats);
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
              (holder, gun, spec, stats) -> {
                GunStats modified = stats;
                for (final Stats listener : listeners) {
                  modified = listener.modify(holder, gun, spec, modified);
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

  private GunEvents() {}
}
