package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.controls.impl.Candidate;
import com.grahambartley.shared.controls.impl.KeyChoice;
import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunKeysTest {

  @Test
  @DisplayName("the gun keys apply while a gun is in either hand")
  void gunHeld() {
    assertTrue(
        GunKeys.HOLDING_GUN.holds(holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)));
    assertTrue(
        GunKeys.HOLDING_GUN.holds(
            holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName("the gun keys do not apply to other ranged weapons or an empty hand")
  void noGun() {
    assertFalse(
        GunKeys.HOLDING_GUN.holds(
            holding(new ItemStack(Items.CROSSBOW), new ItemStack(Items.BOW))));
    assertFalse(GunKeys.HOLDING_GUN.holds(holding(ItemStack.EMPTY, ItemStack.EMPTY)));
  }

  @Test
  @DisplayName("the action keys apply only while the gun is in the main hand")
  void actionsNeedMainHand() {
    assertTrue(
        GunKeys.GUN_IN_MAIN_HAND.holds(holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)));
    assertFalse(
        GunKeys.GUN_IN_MAIN_HAND.holds(
            holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName(
      "on a shared key, a gun key beats a binding that only needs the world while a gun is held")
  void reloadBeatsAWorldBinding() {
    final List<Candidate<String>> onKey =
        List.of(
            new Candidate<>("power", Set.of(Conditions.inWorld())),
            new Candidate<>("reload", GunKeys.CONDITIONS));
    assertEquals(
        Optional.of("reload"),
        KeyChoice.choose(onKey, holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY), null));
    assertEquals(
        Optional.of("power"),
        KeyChoice.choose(onKey, holding(ItemStack.EMPTY, ItemStack.EMPTY), null));
  }

  private static ClientSituation holding(final ItemStack main, final ItemStack off) {
    return new ClientSituation(true, null, List.of(main, off));
  }

  @Test
  @DisplayName("the interact key beats a binding that needs a gun in either hand")
  void beatsEitherHand() {
    assertTrue(KeyChoice.moreSpecific(GunKeys.INTERACT_CONDITIONS, GunKeys.CONDITIONS));
  }

  @Test
  @DisplayName("a mod's binding for its own gun in the main hand beats the interact key")
  void losesToAModsOwnGun() {
    assertTrue(
        KeyChoice.moreSpecific(
            Set.of(Conditions.inWorld(), Conditions.holdingInMainHand(ModGun.class)),
            GunKeys.INTERACT_CONDITIONS));
    assertFalse(
        KeyChoice.tie(
            Set.of(Conditions.inWorld(), Conditions.holdingInMainHand(ModGun.class)),
            GunKeys.INTERACT_CONDITIONS));
  }

  private static final class ModGun extends GunItem {

    private ModGun(final Identifier gun, final Settings settings) {
      super(gun, settings);
    }
  }

  @ParameterizedTest(name = "gun held {0}, also {1}: {2}")
  @CsvSource({"true, true, true", "true, false, false", "false, true, false"})
  @DisplayName("holds with a gun in either hand while the rest holds too")
  void holdingGunWhenHolds(final boolean gun, final boolean also, final boolean applies) {
    final ItemStack off = gun ? new ItemStack(TestItems.PISTOL) : ItemStack.EMPTY;
    assertEquals(
        applies,
        new GunKeys.HoldingGunWhen(() -> also)
            .holds(new ClientSituation(true, null, List.of(ItemStack.EMPTY, off))));
  }

  @Test
  @DisplayName("implies a gun in either hand but not in the main hand")
  void holdingGunWhenImplies() {
    final GunKeys.HoldingGunWhen condition = new GunKeys.HoldingGunWhen(() -> true);
    assertTrue(condition.implies(condition));
    assertTrue(condition.implies(GunKeys.HOLDING_GUN));
    assertFalse(condition.implies(GunKeys.GUN_IN_MAIN_HAND));
  }

  @ParameterizedTest(name = "the rest holds: {0}, {1} gets the key")
  @CsvSource({"true, power", "false, reload"})
  @DisplayName("a key with it beats the reload key only while the rest holds")
  void beatsReload(final boolean also, final String chosen) {
    final List<Candidate<String>> onKey =
        List.of(
            new Candidate<>(
                "power", Set.of(Conditions.inWorld(), new GunKeys.HoldingGunWhen(() -> also))),
            new Candidate<>("reload", GunKeys.CONDITIONS));
    assertEquals(
        Optional.of(chosen),
        KeyChoice.choose(
            onKey,
            new ClientSituation(
                true, null, List.of(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)),
            null));
  }

  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  @DisplayName("every language names the inspect and bash keys")
  void everyLanguage(final String language) {
    final Map<String, String> keys = new HashMap<>();
    final String path = "/assets/" + Guns.MOD_ID + "/lang/" + language + ".json";
    try (InputStream stream = GunKeysTest.class.getResourceAsStream(path)) {
      assertNotNull(stream, "Missing " + path);
      Language.load(stream, keys::put);
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    assertTrue(keys.containsKey(GunKeyNames.INSPECT));
    assertTrue(keys.containsKey(GunKeyNames.BASH));
  }
}
