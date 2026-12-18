package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.state.GunState;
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
  @DisplayName("an empty magazine gun shows its rounds and that it has no magazine")
  void noMagazine() {
    final List<Text> lines =
        GunTooltip.lines(
            TestGuns.servicePistol(), TestGuns.servicePistol().stats(), GunState.EMPTY);
    assertEquals(List.of("rounds", "no_magazine"), keys(lines));
    assertEquals(Formatting.DARK_GRAY.getColorValue(), lines.get(1).getStyle().getColor().getRgb());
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
  @DisplayName("a gun that scales its magazines shows the scaled capacity")
  void scaledMagazine() {
    final GunState state = GunState.EMPTY.withMagazine(TestItems.magazine(12));
    final GunStats extended = TestGuns.servicePistol().stats().with(GunStat.MAGAZINE_SCALE, 1.5);
    final List<Text> lines = GunTooltip.lines(TestGuns.servicePistol(), extended, state);
    final TranslatableTextContent rounds = (TranslatableTextContent) lines.getFirst().getContent();
    assertEquals(List.of(12, 19), List.of(rounds.getArgs()));
  }

  @Test
  @DisplayName("a jammed gun with a mod shows the jam in red and the mod in blue")
  void jammedWithMod() {
    final GunState state =
        GunState.EMPTY
            .withMagazine(TestItems.magazine(3))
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
