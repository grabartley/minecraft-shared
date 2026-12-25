package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class BandTest {

  private static final SkillData DATA =
      new TestData()
          .tree("tree", "{pool:'test:pool'}")
          .tree("shut", "{pool:'test:pool',condition:'test:never'}")
          .tree("other", "{pool:'test:other'}")
          .branch("second", "{tree:'test:tree',order:2}")
          .branch("first", "{tree:'test:tree',order:1}")
          .branch("bare", "{tree:'test:tree',order:3}")
          .branch("hidden", "{tree:'test:tree',learnable:false}")
          .branch("shut", "{tree:'test:shut'}")
          .branch("other", "{tree:'test:other'}")
          .skillIn("first", "a", 0, 0)
          .skillIn("first", "b", 4, 2)
          .skillIn("second", "c", 1, 0)
          .skillIn("hidden", "d", 9, 9)
          .build();

  private final List<Band> bands = Band.of(DATA, id("pool"), tree -> tree.condition().isEmpty());

  @Test
  @DisplayName(
      "Bands hold the open, learnable branches that have skills, in the order of their data")
  void order() {
    assertEquals(List.of(id("first"), id("second")), bands.stream().map(Band::id).toList());
    assertEquals(List.of(id("a"), id("b")), List.copyOf(bands.getFirst().skills().keySet()));
  }

  @Test
  @DisplayName("A band is as high as its lowest skill and the tree as wide as its deepest one")
  void size() {
    assertEquals(3, bands.get(0).lanes());
    assertEquals(1, bands.get(1).lanes());
    assertEquals(5, Band.columns(bands));
    assertEquals(1, Band.columns(List.of()));
  }
}
