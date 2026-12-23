package com.grahambartley.shared.controls.client.impl;

import static com.grahambartley.shared.controls.client.Conditions.inWorld;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.impl.FakeSituation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.StickyKeyBinding;
import net.minecraft.client.util.InputUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class KeyDispatchTest {

  private static final AtomicInteger IDS = new AtomicInteger();
  private static final InputUtil.Key R = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_R);
  private static final InputUtil.Key V = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_V);
  private static final InputUtil.Key J = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_J);

  private final AtomicReference<Situation> situation = new AtomicReference<>(FakeSituation.world());
  private final List<KeyBinding> bindings = new ArrayList<>();
  private final Map<KeyBinding, List<Set<Condition>>> conditions = new HashMap<>();
  private final Map<InputUtil.Key, KeyBinding> vanillaPicks = new HashMap<>();
  private final KeyDispatch dispatch =
      new KeyDispatch(
          situation::get,
          binding -> conditions.getOrDefault(binding, List.of(Set.of())),
          () -> bindings,
          vanillaPicks::get);

  private final KeyBinding firstPower = bind(GLFW.GLFW_KEY_R, Conditions.inWorld());
  private final KeyBinding reload =
      bind(GLFW.GLFW_KEY_R, Conditions.inWorld(), Conditions.holdingTag(FakeSituation.GUNS));

  @Test
  @DisplayName("two bindings on R: reload gets the press with a gun held")
  void reloadWithGun() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    assertSame(reload, press(R));
    assertTrue(reload.isPressed());
    assertFalse(firstPower.isPressed());
  }

  @Test
  @DisplayName("two bindings on R: the first power gets the press with no gun held")
  void powerWithoutGun() {
    assertSame(firstPower, press(R));
    assertTrue(firstPower.isPressed());
    assertFalse(reload.isPressed());
  }

  @Test
  @DisplayName("a held binding is released even when the choice changes while it is held")
  void heldReleases() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    press(R);
    situation.set(FakeSituation.world());
    assertSame(reload, press(R));
    release(R);
    assertFalse(reload.isPressed());
    assertFalse(firstPower.isPressed());
    assertSame(firstPower, press(R));
  }

  @Test
  @DisplayName("nothing is pressed when no binding on the key applies")
  void nothingApplies() {
    situation.set(FakeSituation.nowhere());
    assertNull(press(R));
    assertFalse(firstPower.isPressed());
    assertFalse(reload.isPressed());
  }

  @Test
  @DisplayName("when Minecraft re-reads a held key, only the chosen binding on it is pressed")
  void refreshPressesOnlyTheChosen() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    refresh(true);
    assertTrue(reload.isPressed());
    assertFalse(firstPower.isPressed());
    refresh(false);
    assertFalse(reload.isPressed());
  }

  @Test
  @DisplayName("when Minecraft re-reads a key, a toggle binding that lost the key keeps its state")
  void refreshLeavesALosingToggleAlone() {
    final KeyBinding sneak =
        new StickyKeyBinding(
            "key.gb_controls.test.sneak",
            GLFW.GLFW_KEY_R,
            "key.categories.gb_controls.test",
            () -> true);
    bindings.add(sneak);
    conditions.put(sneak, List.of(Set.of()));
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    refresh(true);
    assertTrue(reload.isPressed());
    assertFalse(sneak.isPressed());
    refresh(false);
    situation.set(FakeSituation.nowhere());
    refresh(true);
    assertTrue(sneak.isPressed());
    refresh(false);
    assertTrue(sneak.isPressed());
  }

  @Test
  @DisplayName("on a key where no binding has conditions, every binding follows the key")
  void refreshFollowsUnconditionedKeys() {
    final KeyBinding one = bind(GLFW.GLFW_KEY_V);
    final KeyBinding two = bind(GLFW.GLFW_KEY_V);
    assertTrue(dispatch.refreshedState(one, true));
    assertTrue(dispatch.refreshedState(two, true));
    assertFalse(dispatch.refreshedState(one, false));
  }

  @Test
  @DisplayName("a key Minecraft reads as up is forgotten, so the next press chooses again")
  void refreshForgetsReleasedKeys() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    press(R);
    refresh(false);
    situation.set(FakeSituation.world());
    assertSame(firstPower, press(R));
  }

  @Test
  @DisplayName("unpressing every key forgets what was held")
  void unpressAllForgets() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    press(R);
    reload.setPressed(false);
    dispatch.afterUnpressAll();
    situation.set(FakeSituation.world());
    assertSame(firstPower, press(R));
  }

  @Test
  @DisplayName("in its screen a screen binding matches and a binding with no conditions does not")
  void screenBindingMatches() {
    final KeyBinding quickStack = bind(GLFW.GLFW_KEY_V, Conditions.screen(HandledScreen.class));
    final KeyBinding talk = bind(GLFW.GLFW_KEY_V);
    situation.set(FakeSituation.inScreen(HandledScreen.class));
    assertTrue(dispatch.allows(quickStack));
    assertFalse(dispatch.allows(talk));
    situation.set(FakeSituation.inScreen(Screen.class));
    assertFalse(dispatch.allows(quickStack));
    assertTrue(dispatch.allows(talk));
    assertSame(talk, press(V));
  }

  @Test
  @DisplayName("bindings on a key with no conditions on it always match, as in vanilla")
  void noConditionsAlwaysMatch() {
    final KeyBinding one = bind(GLFW.GLFW_KEY_V);
    final KeyBinding two = bind(GLFW.GLFW_KEY_V);
    situation.set(FakeSituation.nowhere());
    assertTrue(dispatch.allows(one));
    assertTrue(dispatch.allows(two));
    assertSame(two, press(V));
  }

  @Test
  @DisplayName("in the world, only the binding that gets the press matches its key")
  void onlyChosenMatches() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    assertTrue(dispatch.allows(reload));
    assertFalse(dispatch.allows(firstPower));
    situation.set(FakeSituation.world());
    assertTrue(dispatch.allows(firstPower));
    assertFalse(dispatch.allows(reload));
  }

  @Test
  @DisplayName("while a key is held, the binding holding it keeps matching")
  void heldKeepsMatching() {
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    press(R);
    situation.set(FakeSituation.world());
    assertTrue(dispatch.allows(reload));
    assertFalse(dispatch.allows(firstPower));
  }

  @Test
  @DisplayName("of two tied bindings, only the one Minecraft picked gets the press and matches")
  void tieGoesToVanillaPick() {
    final KeyBinding talk = bind("key.gb_controls.test.b_talk", GLFW.GLFW_KEY_J, inWorld());
    final KeyBinding emote = bind("key.gb_controls.test.a_emote", GLFW.GLFW_KEY_J, inWorld());
    vanillaPicks.put(J, talk);
    assertTrue(dispatch.allows(talk));
    assertFalse(dispatch.allows(emote));
    assertSame(talk, press(J));
    assertFalse(emote.isPressed());
  }

  @Test
  @DisplayName(
      "when Minecraft picked a binding that cannot apply, a tie goes to the id that sorts first")
  void tieFallsBackToFirstId() {
    final KeyBinding talk = bind("key.gb_controls.test.b_talk", GLFW.GLFW_KEY_J, inWorld());
    final KeyBinding emote = bind("key.gb_controls.test.a_emote", GLFW.GLFW_KEY_J, inWorld());
    final KeyBinding sort =
        bind(
            "key.gb_controls.test.c_sort", GLFW.GLFW_KEY_J, Conditions.screen(HandledScreen.class));
    vanillaPicks.put(J, sort);
    assertTrue(dispatch.allows(emote));
    assertFalse(dispatch.allows(talk));
    assertSame(emote, press(J));
  }

  @Test
  @DisplayName("only equally specific bindings that can meet are ties")
  void ties() {
    assertFalse(dispatch.ties(reload, firstPower));
    assertTrue(dispatch.ties(firstPower, bind(GLFW.GLFW_KEY_R, Conditions.inWorld())));
    assertTrue(dispatch.ties(bind(GLFW.GLFW_KEY_V), bind(GLFW.GLFW_KEY_V)));
    assertFalse(
        dispatch.ties(firstPower, bind(GLFW.GLFW_KEY_R, Conditions.screen(HandledScreen.class))));
  }

  @Test
  @DisplayName("a binding that also applies in a narrower situation gets the press only there")
  void alsoApplies() {
    conditions.put(
        firstPower,
        List.of(
            Set.of(inWorld()),
            Set.of(
                inWorld(),
                Conditions.holdingTag(FakeSituation.GUNS),
                Conditions.holdingTag(FakeSituation.SWORDS))));
    assertSame(firstPower, press(R));
    release(R);
    situation.set(FakeSituation.worldHolding(FakeSituation.GUNS));
    assertSame(reload, press(R));
    release(R);
    situation.set(
        new FakeSituation(
            true,
            Optional.empty(),
            Set.of(FakeSituation.GUNS, FakeSituation.SWORDS),
            Set.of(),
            Set.of()));
    assertSame(firstPower, press(R));
    assertFalse(dispatch.ties(reload, firstPower));
  }

  @Test
  @DisplayName("two bindings tie when any situation of one ties with any of the other")
  void anySituationTies() {
    final KeyBinding other = bind(GLFW.GLFW_KEY_R, Conditions.screen(HandledScreen.class));
    assertFalse(dispatch.ties(firstPower, other));
    conditions.put(
        other, List.of(Set.of(Conditions.screen(HandledScreen.class)), Set.of(inWorld())));
    assertTrue(dispatch.ties(firstPower, other));
  }

  private KeyBinding bind(final int code, final Condition... declared) {
    return bind("key.gb_controls.test_" + IDS.incrementAndGet(), code, declared);
  }

  private KeyBinding bind(final String id, final int code, final Condition... declared) {
    final KeyBinding binding =
        new KeyBinding(id, InputUtil.Type.KEYSYM, code, "key.categories.gb_controls.test");
    bindings.add(binding);
    conditions.put(binding, List.of(Set.of(declared)));
    vanillaPicks.put(InputUtil.Type.KEYSYM.createFromCode(code), binding);
    return binding;
  }

  private KeyBinding press(final InputUtil.Key key) {
    final KeyBinding target = dispatch.pressTarget(key, true, vanillaPicks.get(key));
    if (target != null) {
      target.setPressed(true);
    }
    return dispatch.countTarget(key, vanillaPicks.get(key));
  }

  private void refresh(final boolean keyDown) {
    for (final KeyBinding binding : bindings) {
      binding.setPressed(dispatch.refreshedState(binding, keyDown));
    }
  }

  private void release(final InputUtil.Key key) {
    final KeyBinding target = dispatch.pressTarget(key, false, vanillaPicks.get(key));
    if (target != null) {
      target.setPressed(false);
    }
  }
}
