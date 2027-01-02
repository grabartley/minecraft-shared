package com.grahambartley.shared.hud.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class StingerTest {

  private static final double ALWAYS = Double.POSITIVE_INFINITY;
  private static final FilmStrip STAR = strip("star");
  private static final FilmStrip GOLD = strip("gold");
  private static final FilmStrip SPARKS = strip("sparks");
  private static final Ribbon RIBBON =
      new Ribbon(Identifier.of("test", "ribbon"), Text.literal("You win"), 0xFFFFFF, 1.1);

  private static FilmStrip strip(final String name) {
    return FilmStrip.once(Identifier.of("test", name), 48, 16);
  }

  @Test
  void layersStayInOrderAndTheOnesAddedAfterTheRibbonGoOverIt() {
    final Stinger stinger =
        Stinger.lasting(4.0)
            .withLayer(STAR, 0.4, 2.1)
            .withLayer(GOLD, 2.1)
            .withRibbon(RIBBON)
            .withLayer(SPARKS, 3.0);
    assertEquals(
        List.of(new Stinger.Layer(STAR, 0.4, 2.1), new Stinger.Layer(GOLD, 2.1, ALWAYS)),
        stinger.underRibbon());
    assertEquals(Optional.of(RIBBON), stinger.ribbon());
    assertEquals(List.of(new Stinger.Layer(SPARKS, 3.0, ALWAYS)), stinger.overRibbon());
  }

  @Test
  void addingAPartKeepsTheOthersAndLeavesTheFirstStingerAlone() {
    final Stinger plain =
        Stinger.lasting(4.0)
            .withLayer(STAR, 0.4)
            .withRibbon(RIBBON)
            .withItems(List.of(new ItemStack(Items.DIAMOND)), 2.0);
    final Stinger tuned = plain.withTune(SoundEvents.ENTITY_PLAYER_LEVELUP);
    assertEquals(Optional.empty(), plain.tune());
    assertEquals(Optional.of(SoundEvents.ENTITY_PLAYER_LEVELUP), tuned.tune());
    assertEquals(4.0, tuned.seconds());
    assertEquals(plain.underRibbon(), tuned.underRibbon());
    assertEquals(plain.ribbon(), tuned.ribbon());
    assertEquals(2.0, tuned.itemsFrom());
    assertEquals(Items.DIAMOND, tuned.items().getFirst().getItem());
  }

  @Test
  void itemsChangedAfterwardsDoNotChangeTheStinger() {
    final ItemStack stack = new ItemStack(Items.DIAMOND);
    final List<ItemStack> stacks = new ArrayList<>(List.of(stack));
    final Stinger stinger = Stinger.lasting(4.0).withItems(stacks, 2.0);
    stack.setCount(0);
    stacks.clear();
    assertEquals(1, stinger.items().size());
    assertEquals(Items.DIAMOND, stinger.items().getFirst().getItem());
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
  void aStingerHasToLast(final double seconds) {
    assertThrows(IllegalArgumentException.class, () -> Stinger.lasting(seconds));
  }

  @Test
  void theRibbonAndTheItemsNeedATime() {
    final Stinger stinger = Stinger.lasting(4.0);
    assertThrows(
        IllegalArgumentException.class,
        () -> new Ribbon(RIBBON.sprite(), RIBBON.text(), 0xFFFFFF, Double.NaN));
    assertThrows(IllegalArgumentException.class, () -> stinger.withItems(List.of(), Double.NaN));
  }

  @ParameterizedTest
  @CsvSource({"2.0, 2.0", "2.0, 1.0", "NaN, 1.0", "1.0, NaN"})
  void aLayerHasToEndAfterItStarts(final double from, final double until) {
    final Stinger stinger = Stinger.lasting(4.0);
    assertThrows(IllegalArgumentException.class, () -> stinger.withLayer(STAR, from, until));
  }
}
