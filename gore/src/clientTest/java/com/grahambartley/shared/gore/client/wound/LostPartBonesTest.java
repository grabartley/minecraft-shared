package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import software.bernie.geckolib.cache.object.GeoBone;

class LostPartBonesTest {

  static final List<String> NAMES =
      List.of("head", "right_arm", "left_arm", "right_leg", "left_leg", "right_boot", "left_boot");

  private static Map<String, GeoBone> bones() {
    final java.util.LinkedHashMap<String, GeoBone> bones = new java.util.LinkedHashMap<>();
    NAMES.forEach(name -> bones.put(name, new GeoBone(null, name, false, 0.0, false, false)));
    return bones;
  }

  private static List<GeoBone> hide(final BodyState body, final Map<String, GeoBone> bones) {
    return LostPartBones.hide(
        body,
        bones.get("head"),
        bones.get("right_arm"),
        bones.get("left_arm"),
        bones.get("right_leg"),
        bones.get("left_leg"),
        bones.get("right_boot"),
        bones.get("left_boot"));
  }

  @ParameterizedTest(name = "lost {0} hides {1}")
  @CsvSource({
    "HEAD, head",
    "RIGHT_ARM, right_arm",
    "LEFT_ARM, left_arm",
    "RIGHT_LEG, right_leg right_boot",
    "LEFT_LEG, left_leg left_boot"
  })
  @DisplayName("worn pieces on a lost part are hidden, and only those")
  void hides(final BodyPart lost, final String hidden) {
    final Map<String, GeoBone> bones = bones();
    final List<GeoBone> changed = hide(BodyState.WHOLE.cut(lost, 0L, 0), bones);
    final List<String> gone = List.of(hidden.split(" "));
    bones.forEach((name, bone) -> assertEquals(gone.contains(name), bone.isHidden(), name));
    assertEquals(gone.size(), changed.size());
    LostPartBones.show(changed);
    bones.forEach((name, bone) -> assertEquals(false, bone.isHidden(), name));
  }

  @ParameterizedTest(name = "lost {0}, already hidden")
  @CsvSource({"HEAD, head", "RIGHT_LEG, right_boot"})
  @DisplayName("a bone the armour had already hidden is left hidden after the body is drawn")
  void keepsOwnHiding(final BodyPart lost, final String already) {
    final Map<String, GeoBone> bones = bones();
    bones.get(already).setHidden(true);
    LostPartBones.show(hide(BodyState.WHOLE.cut(lost, 0L, 0), bones));
    bones.forEach((name, bone) -> assertEquals(name.equals(already), bone.isHidden(), name));
  }

  @ParameterizedTest(name = "{0} missing from the armour")
  @EnumSource(BodyPart.class)
  @DisplayName("an armour piece with no bone for the part is left alone")
  void missingBones(final BodyPart lost) {
    assertEquals(
        List.of(),
        LostPartBones.hide(
            BodyState.WHOLE.cut(lost, 0L, 0), null, null, null, null, null, null, null));
  }
}
