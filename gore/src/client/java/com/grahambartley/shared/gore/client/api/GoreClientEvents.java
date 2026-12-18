package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.LostPart;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import com.grahambartley.shared.gore.client.wound.LimbPass;
import com.grahambartley.shared.gore.client.wound.PieceFate;
import com.grahambartley.shared.gore.client.wound.WoundLook;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class GoreClientEvents {

  @FunctionalInterface
  public interface Hidden {
    boolean hidden(LivingEntity entity);
  }

  @FunctionalInterface
  public interface Fate {
    PieceFate fate(LivingEntity entity, PieceFate fate);
  }

  @FunctionalInterface
  public interface Crumbling {
    void crumble(ClientWorld world, Vec3d at);
  }

  @FunctionalInterface
  public interface Look {
    WoundLook look(
        LivingEntity entity, BodyPart part, LostPart lost, GoreLevel gore, WoundLook look);
  }

  @FunctionalInterface
  public interface Limbs {
    List<LimbPass> limbs(LivingEntity entity);
  }

  @FunctionalInterface
  public interface LevelChanged {
    void changed(GoreLevel before, GoreLevel after);
  }

  @FunctionalInterface
  public interface SignText {
    Text text(PlayerEntity player, BodyPart part, LostPart lost, Text text);
  }

  public static final Event<Hidden> BODY_HIDDEN =
      EventFactory.createArrayBacked(
          Hidden.class,
          listeners ->
              entity -> {
                for (final Hidden listener : listeners) {
                  if (listener.hidden(entity)) {
                    return true;
                  }
                }
                return false;
              });

  public static final Event<Fate> PIECE_FATE =
      EventFactory.createArrayBacked(
          Fate.class,
          listeners ->
              (entity, fate) -> {
                PieceFate chosen = fate;
                for (final Fate listener : listeners) {
                  chosen = listener.fate(entity, chosen);
                }
                return chosen;
              });

  public static final Event<Crumbling> CRUMBLING =
      EventFactory.createArrayBacked(
          Crumbling.class,
          listeners ->
              (world, at) -> {
                for (final Crumbling listener : listeners) {
                  listener.crumble(world, at);
                }
              });

  public static final Event<Look> WOUND_LOOK =
      EventFactory.createArrayBacked(
          Look.class,
          listeners ->
              (entity, part, lost, gore, look) -> {
                WoundLook chosen = look;
                for (final Look listener : listeners) {
                  chosen = listener.look(entity, part, lost, gore, chosen);
                }
                return chosen;
              });

  public static final Event<Limbs> LIMBS =
      EventFactory.createArrayBacked(
          Limbs.class,
          listeners ->
              entity -> {
                final List<LimbPass> passes = new ArrayList<>();
                for (final Limbs listener : listeners) {
                  passes.addAll(listener.limbs(entity));
                }
                return List.copyOf(passes);
              });

  public static final Event<SignText> SIGN_TEXT =
      EventFactory.createArrayBacked(
          SignText.class,
          listeners ->
              (player, part, lost, text) -> {
                Text chosen = text;
                for (final SignText listener : listeners) {
                  chosen = listener.text(player, part, lost, chosen);
                }
                return chosen;
              });

  public static final Event<LevelChanged> LEVEL_CHANGED =
      EventFactory.createArrayBacked(
          LevelChanged.class,
          listeners ->
              (before, after) -> {
                for (final LevelChanged listener : listeners) {
                  listener.changed(before, after);
                }
              });

  private GoreClientEvents() {}
}
