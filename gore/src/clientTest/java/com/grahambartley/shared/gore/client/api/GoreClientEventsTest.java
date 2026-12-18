package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.LostPart;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import com.grahambartley.shared.gore.client.wound.LimbModel;
import com.grahambartley.shared.gore.client.wound.LimbPass;
import com.grahambartley.shared.gore.client.wound.PieceFate;
import com.grahambartley.shared.gore.client.wound.WoundLook;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoreClientEventsTest {

  private static final LostPart LOST = LostPart.missing(0L, 100);
  private static final WoundLook GROWN =
      new WoundLook(Identifier.of("test", "textures/entity/wound/grown.png"));
  private static final LimbModel MODEL =
      new LimbModel(
          Identifier.of("test", "geo/entity/limb.geo.json"),
          Identifier.of("test", "textures/entity/limb.png"));
  private static final LimbPass FITTED = LimbPass.of(MODEL, Set.of(BodyPart.LEFT_ARM));
  private static final LimbPass GROWING = new LimbPass(MODEL, "_flesh", Set.of(BodyPart.HEAD));
  private static final List<Vec3d> CRUMBLED = new ArrayList<>();
  private static boolean listening;
  private static boolean hidden;

  @BeforeAll
  static void listen() {
    GoreClientEvents.BODY_HIDDEN.register(entity -> false);
    GoreClientEvents.BODY_HIDDEN.register(entity -> listening && hidden);
    GoreClientEvents.PIECE_FATE.register((entity, fate) -> listening ? PieceFate.CRUMBLES : fate);
    GoreClientEvents.CRUMBLING.register(
        (world, at) -> {
          if (listening) {
            CRUMBLED.add(at);
          }
        });
    GoreClientEvents.CRUMBLING.register(
        (world, at) -> {
          if (listening) {
            CRUMBLED.add(at.add(0.0, 1.0, 0.0));
          }
        });
    GoreClientEvents.WOUND_LOOK.register(
        (entity, part, lost, gore, look) ->
            listening && part == BodyPart.HEAD && gore != GoreLevel.OFF ? GROWN : look);
    GoreClientEvents.WOUND_LOOK.register(
        (entity, part, lost, gore, look) ->
            listening && look == GROWN && lost.bleeding(10L) ? WoundLook.FRESH : look);
    GoreClientEvents.LIMBS.register(entity -> listening ? List.of(FITTED) : List.of());
    GoreClientEvents.LIMBS.register(entity -> listening ? List.of(GROWING) : List.of());
    GoreClientEvents.SIGN_TEXT.register(
        (player, part, lost, text) ->
            listening && part == BodyPart.LEFT_LEG ? Text.literal("1:00") : text);
    GoreClientEvents.SIGN_TEXT.register(
        (player, part, lost, text) -> listening ? Text.empty().append(text).append(" !") : text);
  }

  @BeforeEach
  void start() {
    CRUMBLED.clear();
    hidden = false;
    listening = true;
  }

  @AfterEach
  void stop() {
    listening = false;
  }

  @Test
  @DisplayName("a body is hidden when any listener hides it")
  void hiddenWhenAnyListenerSays() {
    assertFalse(GoreClientEvents.BODY_HIDDEN.invoker().hidden(null));
    hidden = true;
    assertTrue(GoreClientEvents.BODY_HIDDEN.invoker().hidden(null));
  }

  @Test
  @DisplayName("a listener can make a piece crumble, and every listener adds to the crumble")
  void pieceFate() {
    assertEquals(
        PieceFate.CRUMBLES, GoreClientEvents.PIECE_FATE.invoker().fate(null, PieceFate.FADES));
    GoreClientEvents.CRUMBLING.invoker().crumble(null, Vec3d.ZERO);
    assertEquals(List.of(Vec3d.ZERO, new Vec3d(0.0, 1.0, 0.0)), CRUMBLED);
  }

  @Test
  @DisplayName("each listener sees the look the one before it chose")
  void woundLook() {
    assertEquals(
        GROWN,
        GoreClientEvents.WOUND_LOOK
            .invoker()
            .look(
                null,
                BodyPart.HEAD,
                LostPart.missing(-500L, 100),
                GoreLevel.FULL,
                WoundLook.CLOSED));
    assertEquals(
        WoundLook.FRESH,
        GoreClientEvents.WOUND_LOOK
            .invoker()
            .look(null, BodyPart.HEAD, LOST, GoreLevel.FULL, WoundLook.CLOSED));
    assertEquals(
        WoundLook.WRAPPED,
        GoreClientEvents.WOUND_LOOK
            .invoker()
            .look(null, BodyPart.HEAD, LOST, GoreLevel.OFF, WoundLook.WRAPPED));
  }

  @Test
  @DisplayName("every listener's limb passes are drawn, in the order they were added")
  void limbs() {
    assertEquals(List.of(FITTED, GROWING), GoreClientEvents.LIMBS.invoker().limbs(null));
  }

  @Test
  @DisplayName("each listener can change a lost part's sign text in turn")
  void signText() {
    final Text name = Text.literal("Left leg lost");
    assertEquals(
        Text.empty().append(Text.literal("1:00")).append(" !"),
        GoreClientEvents.SIGN_TEXT.invoker().text(null, BodyPart.LEFT_LEG, LOST, name));
    assertEquals(
        Text.empty().append(name).append(" !"),
        GoreClientEvents.SIGN_TEXT.invoker().text(null, BodyPart.RIGHT_ARM, LOST, name));
  }

  @Test
  @DisplayName("with no one listening the module's defaults stand")
  void defaults() {
    listening = false;
    assertFalse(GoreClientEvents.BODY_HIDDEN.invoker().hidden(null));
    assertEquals(
        PieceFate.FADES, GoreClientEvents.PIECE_FATE.invoker().fate(null, PieceFate.FADES));
    assertEquals(List.of(), GoreClientEvents.LIMBS.invoker().limbs(null));
  }
}
