package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunDataTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");
  private static final Identifier MUSKET = Identifier.of("test", "musket");
  private static final AmmoSpec NUGGETS =
      new AmmoSpec(
          ItemMatch.item(Identifier.ofVanilla("iron_nugget")), StatChanges.NONE, GunEffects.NONE);
  private static final ModSpec SIGHT =
      new ModSpec(
          ItemMatch.item(Identifier.ofVanilla("spyglass")),
          "sight",
          StatChanges.of(GunStat.ZOOM, StatChange.set(2)),
          Map.of(),
          Optional.empty(),
          GunEffects.NONE);

  private static GunData data() {
    return new GunData(
        Map.of(PISTOL, TestGuns.wheellock(), MUSKET, TestGuns.shotgun()),
        Map.of(Identifier.of("test", "nugget"), NUGGETS),
        Map.of(Identifier.of("test", "sight"), SIGHT));
  }

  @Test
  @DisplayName("a gun is found by its id")
  void gun() {
    assertEquals(Optional.of(TestGuns.wheellock()), data().gun(PISTOL));
    assertEquals(Optional.empty(), data().gun(Identifier.of("test", "cannon")));
  }

  @Test
  @DisplayName("ammo and mods are found by the item that matches them")
  void byItem() {
    assertEquals(Optional.of(NUGGETS), data().ammoFor(new ItemStack(Items.IRON_NUGGET)));
    assertEquals(Optional.empty(), data().ammoFor(new ItemStack(Items.ARROW)));
    assertEquals(Optional.of(SIGHT), data().modFor(new ItemStack(Items.SPYGLASS)));
    assertEquals(Optional.empty(), data().modFor(new ItemStack(Items.IRON_NUGGET)));
  }

  @Test
  @DisplayName("guns keep one order by id, so every side lists them the same")
  void sorted() {
    assertEquals(List.of(MUSKET, PISTOL), List.copyOf(data().guns().keySet()));
  }

  @Test
  @DisplayName("an override replaces a gun's stat and keeps the rest")
  void withOverrides() {
    final GunData overridden =
        data()
            .withOverrides(
                GunOverrides.NONE
                    .with(PISTOL, GunStat.DAMAGE, 12)
                    .with(Identifier.of("test", "cannon"), GunStat.DAMAGE, 50));
    final GunStats stats = overridden.gun(PISTOL).orElseThrow().stats();
    assertEquals(12.0, stats.get(GunStat.DAMAGE));
    assertEquals(130.0, stats.get(GunStat.RELOAD_TICKS));
    assertEquals(data().gun(MUSKET), overridden.gun(MUSKET));
    assertEquals(Optional.empty(), overridden.gun(Identifier.of("test", "cannon")));
  }

  @Test
  @DisplayName("gun data writes out and reads back the same, as the server sends it")
  void roundTrip() {
    final GunData data = data();
    assertEquals(
        data,
        GunData.CODEC
            .parse(JsonOps.INSTANCE, GunData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow())
            .getOrThrow());
  }
}
