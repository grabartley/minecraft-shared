package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunTooltipTest {

  private static List<String> keys(final List<Text> lines) {
    return lines.stream()
        .map(line -> ((TranslatableTextContent) line.getContent()).getKey())
        .map(key -> key.substring(GunTooltip.PREFIX.length()))
        .toList();
  }

  @Test
  @DisplayName("an empty magazine gun shows only its rounds")
  void emptyGun() {
    final List<Text> lines =
        GunTooltip.lines(
            TestGuns.servicePistol(), TestGuns.servicePistol().stats(), GunState.EMPTY);
    assertEquals(List.of("rounds"), keys(lines));
    assertEquals(Formatting.GRAY.getColorValue(), lines.getFirst().getStyle().getColor().getRgb());
  }

  @Test
  @DisplayName("a loaded muzzle loader shows its rounds, its ball and its charge")
  void muzzleLoader() {
    final GunState state =
        GunState.EMPTY.withCharge(19).withChamber(new ItemStack(Items.IRON_NUGGET));
    final List<Text> lines =
        GunTooltip.lines(TestGuns.wheellock(), TestGuns.wheellock().stats(), state);
    assertEquals(List.of("rounds", "ammo", "charge"), keys(lines));
    final TranslatableTextContent rounds = (TranslatableTextContent) lines.getFirst().getContent();
    assertEquals(List.of(1, 1), List.of(rounds.getArgs()));
    assertEquals(
        List.of(19, 20), List.of(((TranslatableTextContent) lines.get(2).getContent()).getArgs()));
  }

  @Test
  @DisplayName("a gun with a magazine mod shows the changed capacity")
  void changedCapacity() {
    final GunState state = GunState.EMPTY.withFeed(TestItems.feed(12));
    final GunStats extended = TestGuns.servicePistol().stats().with(GunStat.CAPACITY, 18);
    final List<Text> lines = GunTooltip.lines(TestGuns.servicePistol(), extended, state);
    final TranslatableTextContent rounds = (TranslatableTextContent) lines.getFirst().getContent();
    assertEquals(List.of(12, 18), List.of(rounds.getArgs()));
  }

  @Test
  @DisplayName("a jammed gun with a mod shows the jam in red and the mod in blue")
  void jammedWithMod() {
    final GunState state =
        GunState.EMPTY
            .withFeed(TestItems.feed(3))
            .withJammed(true)
            .withMods(Map.of("muzzle", new ItemStack(TestItems.SUPPRESSOR)));
    final List<Text> lines =
        GunTooltip.lines(TestGuns.servicePistol(), TestGuns.servicePistol().stats(), state);
    assertEquals(List.of("rounds", "jammed", "mod"), keys(lines));
    assertEquals(Formatting.RED.getColorValue(), lines.get(1).getStyle().getColor().getRgb());
    assertEquals(Formatting.BLUE.getColorValue(), lines.get(2).getStyle().getColor().getRgb());
    final Text slot = (Text) ((TranslatableTextContent) lines.get(2).getContent()).getArgs()[0];
    assertEquals(
        GunTooltip.PREFIX + "slot.muzzle", ((TranslatableTextContent) slot.getContent()).getKey());
    assertEquals("muzzle", ((TranslatableTextContent) slot.getContent()).getFallback());
  }
}
