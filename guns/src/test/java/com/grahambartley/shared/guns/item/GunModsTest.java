package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.data.StatChange;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunModsTest {

  private static final String MUZZLE = "muzzle";

  private static GunSpec slotted() {
    final GunSpec base = TestGuns.servicePistol();
    return TestGuns.reshaped(
        base,
        base.action(),
        base.water(),
        Map.of(MUZZLE, List.of(TestItems.match(TestItems.SUPPRESSOR))));
  }

  private static ModSpec suppressor(final Optional<Identifier> worn) {
    return new ModSpec(
        TestItems.match(TestItems.SUPPRESSOR),
        MUZZLE,
        StatChanges.of(GunStat.HEARD_AT, StatChange.set(8)),
        Map.of(),
        worn,
        GunEffects.NONE);
  }

  private static GunData data(final GunSpec spec, final ModSpec mod) {
    return new GunData(
        Map.of(TestItems.PISTOL_ID, spec),
        Map.of(),
        Map.of(Identifier.of(TestItems.NAMESPACE, "suppressor"), mod));
  }

  private static GunData data() {
    return data(
        slotted(), suppressor(Optional.of(Registries.ITEM.getId(TestItems.WORN_SUPPRESSOR))));
  }

  @Test
  @DisplayName("a mod fits a gun that has a slot for it")
  void fitting() {
    final ItemStack suppressor = new ItemStack(TestItems.SUPPRESSOR);
    assertEquals(MUZZLE, GunMods.fitting(slotted(), data(), suppressor).orElseThrow().slot());
    assertTrue(GunMods.fitting(TestGuns.servicePistol(), data(), suppressor).isEmpty());
    assertTrue(GunMods.fitting(slotted(), data(), new ItemStack(Items.STICK)).isEmpty());
  }

  @Test
  @DisplayName("a gun names the slot a mod would go in, even when another mod is in it")
  void slotFor() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final ItemStack suppressor = new ItemStack(TestItems.SUPPRESSOR);
    assertEquals(Optional.of(MUZZLE), GunMods.slotFor(gun, suppressor, data()));
    GunMods.fit(gun, suppressor, data());
    assertEquals(Optional.of(MUZZLE), GunMods.slotFor(gun, suppressor, data()));
    assertEquals(Optional.empty(), GunMods.slotFor(gun, new ItemStack(Items.STICK), data()));
  }

  @Test
  @DisplayName("fitting a mod puts one in its slot and hands back what was there")
  void fits() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final ItemStack held = new ItemStack(TestItems.SUPPRESSOR, 2);
    assertTrue(GunMods.fit(gun, held, data()).orElseThrow().isEmpty());
    assertEquals(1, GunComponents.state(gun).mods().get(MUZZLE).getCount());
    final ItemStack second = new ItemStack(TestItems.SUPPRESSOR);
    second.setDamage(1);
    final ItemStack removed = GunMods.fit(gun, second, data()).orElseThrow();
    assertEquals(0, removed.getDamage());
    assertEquals(1, GunComponents.state(gun).mods().get(MUZZLE).getDamage());
  }

  @Test
  @DisplayName("a mod does not fit an item that is not a known gun")
  void fitsOnlyGuns() {
    final ItemStack suppressor = new ItemStack(TestItems.SUPPRESSOR);
    assertTrue(GunMods.fit(new ItemStack(Items.CROSSBOW), suppressor, data()).isEmpty());
    assertTrue(GunMods.fit(new ItemStack(TestItems.PISTOL), suppressor, GunData.EMPTY).isEmpty());
  }

  @Test
  @DisplayName("removing a mod empties its slot and hands it back")
  void removes() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunMods.fit(gun, new ItemStack(TestItems.SUPPRESSOR), data());
    assertEquals(TestItems.SUPPRESSOR, GunMods.remove(gun, MUZZLE).getItem());
    assertTrue(GunComponents.state(gun).mods().isEmpty());
    assertTrue(GunMods.remove(gun, MUZZLE).isEmpty());
  }

  @Test
  @DisplayName("each shot wears a mod until it turns into its worn item")
  void wears() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunMods.fit(gun, new ItemStack(TestItems.SUPPRESSOR), data());
    GunMods.wear(gun, data());
    assertEquals(1, GunComponents.state(gun).mods().get(MUZZLE).getDamage());
    GunMods.wear(gun, data());
    assertEquals(TestItems.WORN_SUPPRESSOR, GunComponents.state(gun).mods().get(MUZZLE).getItem());
    final GunState worn = GunComponents.state(gun);
    GunMods.wear(gun, data());
    assertEquals(worn, GunComponents.state(gun));
  }

  @Test
  @DisplayName("a mod with no worn item is used up")
  void usedUp() {
    final ItemStack nearlyGone = new ItemStack(TestItems.SUPPRESSOR);
    nearlyGone.setDamage(TestItems.SUPPRESSOR_USES - 1);
    assertTrue(GunMods.worn(nearlyGone, data(slotted(), suppressor(Optional.empty()))).isEmpty());
    final ItemStack plain = new ItemStack(Items.STICK);
    assertEquals(plain, GunMods.worn(plain, data()));
  }

  @Test
  @DisplayName("the fitted mods are listed by slot as copies")
  void fitted() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    assertTrue(GunMods.fitted(gun).isEmpty());
    GunMods.fit(gun, new ItemStack(TestItems.SUPPRESSOR), data());
    final Map<String, ItemStack> fitted = GunMods.fitted(gun);
    assertEquals(TestItems.SUPPRESSOR, fitted.get(MUZZLE).getItem());
    fitted.get(MUZZLE).setCount(0);
    assertEquals(1, GunMods.fitted(gun).get(MUZZLE).getCount());
  }

  @Test
  @DisplayName("the guns a mod fits are named, and a gun with no slot for it is not")
  void gunsFitting() {
    final ItemStack suppressor = new ItemStack(TestItems.SUPPRESSOR);
    assertEquals(
        List.of(new ItemStack(TestItems.PISTOL).getName()),
        GunMods.gunsFitting(data(), suppressor));
    assertEquals(
        List.of(),
        GunMods.gunsFitting(
            data(TestGuns.servicePistol(), suppressor(Optional.empty())), suppressor));
  }
}
