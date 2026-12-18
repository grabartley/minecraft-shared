package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.TestBodies;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HandRulesTest {

  @ParameterizedTest(name = "lost {0}, {1}-handed: fights with {2}")
  @CsvSource({
    "'', RIGHT, RIGHT",
    "RIGHT_ARM, RIGHT, LEFT",
    "LEFT_ARM, RIGHT, RIGHT",
    "LEFT_ARM, LEFT, RIGHT",
    "RIGHT_ARM LEFT_ARM, RIGHT, RIGHT",
    "RIGHT_LEG, LEFT, LEFT"
  })
  @DisplayName("the arm left becomes the fighting arm")
  void mainArm(final String lost, final Arm natural, final Arm expected) {
    assertEquals(expected, HandRules.mainArm(natural, TestBodies.lost(lost)));
  }

  @ParameterizedTest(name = "lost {0}: both {1}, any {2}")
  @CsvSource({
    "'', true, true",
    "RIGHT_ARM, false, true",
    "LEFT_ARM, false, true",
    "RIGHT_ARM LEFT_ARM, false, false",
    "LEFT_LEG, true, true"
  })
  @DisplayName("arms are counted from the body")
  void arms(final String lost, final boolean both, final boolean any) {
    assertEquals(both, HandRules.bothArms(TestBodies.lost(lost)));
    assertEquals(any, HandRules.anyArm(TestBodies.lost(lost)));
  }

  @ParameterizedTest(name = "already lost {0}, {1}-handed, now losing {2}: {3}")
  @CsvSource({
    "'', RIGHT, RIGHT_ARM, MAIN_HAND",
    "'', RIGHT, LEFT_ARM, OFF_HAND",
    "'', LEFT, LEFT_ARM, MAIN_HAND",
    "'', LEFT, RIGHT_ARM, OFF_HAND",
    "RIGHT_ARM, RIGHT, LEFT_ARM, MAIN_HAND",
    "LEFT_ARM, RIGHT, RIGHT_ARM, MAIN_HAND"
  })
  @DisplayName("the hand that drops is the one on the arm that comes off")
  void handOn(final String lost, final Arm natural, final BodyPart arm, final Hand expected) {
    assertEquals(expected, HandRules.handOn(natural, TestBodies.lost(lost), arm));
  }

  @ParameterizedTest(name = "lost {0}, two-handed {1}, {2}: wields {3}, uses {4}")
  @CsvSource({
    "'', true, BOW, true, true",
    "RIGHT_ARM, true, BOW, false, false",
    "RIGHT_ARM, true, CROSSBOW, false, false",
    "LEFT_ARM, true, BOW, false, false",
    "LEFT_ARM, true, CROSSBOW, false, false",
    "LEFT_ARM, false, BLOCK, true, true",
    "RIGHT_ARM LEFT_ARM, false, NONE, false, false",
    "RIGHT_ARM LEFT_ARM, false, EAT, false, true",
    "RIGHT_ARM LEFT_ARM, false, DRINK, false, true",
    "RIGHT_ARM LEFT_ARM, true, BOW, false, false",
    "RIGHT_LEG LEFT_LEG, true, BOW, false, false",
    "RIGHT_LEG LEFT_LEG, true, CROSSBOW, false, false",
    "RIGHT_LEG LEFT_LEG, false, BLOCK, true, true",
    "RIGHT_LEG LEFT_LEG*, true, BOW, true, true"
  })
  @DisplayName("one arm or a crawl cannot draw a bow, and no arms can still eat and drink")
  void uses(
      final String lost,
      final boolean twoHanded,
      final UseAction action,
      final boolean wields,
      final boolean uses) {
    assertEquals(wields, HandRules.wields(TestBodies.lost(lost), twoHanded));
    assertEquals(uses, HandRules.mayUse(TestBodies.lost(lost), twoHanded, action));
  }

  @ParameterizedTest(name = "lost {0}, holding {1}, two-handed {2}: aims {3}")
  @CsvSource({
    "'', true, true, true",
    "'', false, true, false",
    "LEFT_ARM, true, true, false",
    "RIGHT_ARM, true, true, false",
    "LEFT_ARM, true, false, true",
    "RIGHT_ARM LEFT_ARM, true, false, false",
    "RIGHT_LEG, true, true, true",
    "RIGHT_LEG LEFT_LEG, true, true, false",
    "RIGHT_LEG LEFT_LEG*, true, true, true",
    "RIGHT_ARM*, true, true, true"
  })
  @DisplayName("a mob aims a held weapon only with the arms and footing to wield it")
  void aims(final String lost, final boolean holding, final boolean twoHanded, final boolean aims) {
    assertEquals(aims, HandRules.aims(holding, TestBodies.lost(lost), twoHanded));
  }

  @ParameterizedTest(name = "aimed {0}, aims now {1}: changes stance {2}")
  @CsvSource({"true, true, false", "false, false, false", "true, false, true", "false, true, true"})
  @DisplayName("a mob switches between shooting and melee only when what it can aim changes")
  void changesStance(final boolean aimed, final boolean aims, final boolean changes) {
    assertEquals(changes, HandRules.changesStance(aimed, aims));
  }

  @ParameterizedTest(name = "lost {0}, bites without arms {1}: strikes {2}")
  @CsvSource({
    "'', false, true",
    "RIGHT_ARM, false, true",
    "RIGHT_ARM LEFT_ARM, false, false",
    "RIGHT_ARM LEFT_ARM, true, true",
    "HEAD, false, true",
    "HEAD RIGHT_ARM, true, true",
    "HEAD RIGHT_ARM LEFT_ARM, true, false"
  })
  @DisplayName("a body with no arms strikes only if it bites, and biting needs a head")
  void strikes(final String lost, final boolean bites, final boolean strikes) {
    assertEquals(strikes, HandRules.strikes(TestBodies.lost(lost), bites));
  }

  @ParameterizedTest(name = "player {0}, drop chance {1}: drops {2}")
  @CsvSource({"true, 0, true", "false, 0, false", "false, 0.085, true", "false, 2, true"})
  @DisplayName("a player always drops what a lost hand held, a mob only what it could ever drop")
  void drops(final boolean player, final float chance, final boolean drops) {
    assertEquals(drops, HandRules.dropsLostItem(player, chance));
  }

  @ParameterizedTest(name = "player {0}, lost {1}, now missing {2}: carries across {3}")
  @CsvSource({
    "true, MAIN_HAND, RIGHT_ARM, true",
    "true, OFF_HAND, LEFT_ARM, false",
    "true, MAIN_HAND, RIGHT_ARM LEFT_ARM, false",
    "false, MAIN_HAND, RIGHT_ARM, false"
  })
  @DisplayName(
      "a player losing the sword arm keeps what the other hand held, in the hand that fights")
  void carriesAcross(
      final boolean player, final Hand lost, final String missing, final boolean carries) {
    assertEquals(carries, HandRules.carriesAcross(player, lost, TestBodies.lost(missing)));
  }

  @ParameterizedTest(name = "armed {0}, holding {1}, wields it {2}, wields kit {3}: {4}")
  @CsvSource({
    "false, false, false, true, KEEP",
    "true, true, true, true, KEEP",
    "true, false, false, true, DRAW",
    "true, true, false, true, DRAW",
    "true, true, false, false, EMPTY",
    "true, false, false, false, KEEP"
  })
  @DisplayName("an armed hunter draws its kit weapon in a hand that can wield it, or fights bare")
  void grip(
      final boolean armed,
      final boolean holding,
      final boolean wieldsHeld,
      final boolean wieldsKit,
      final HandRules.Grip grip) {
    assertEquals(grip, HandRules.grip(armed, holding, wieldsHeld, wieldsKit));
  }

  @ParameterizedTest(name = "lost {0}, emptying {1}: {2}")
  @CsvSource({
    "'', false, true",
    "RIGHT_ARM, false, false",
    "RIGHT_ARM, true, true",
    "RIGHT_ARM LEFT_ARM, false, false"
  })
  @DisplayName("only a body with both arms takes something into the off hand")
  void holdsOffHand(final String lost, final boolean emptying, final boolean holds) {
    assertEquals(holds, HandRules.holdsOffHand(TestBodies.lost(lost), emptying));
  }
}
