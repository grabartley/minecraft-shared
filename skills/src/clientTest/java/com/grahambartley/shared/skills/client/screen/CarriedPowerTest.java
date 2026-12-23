package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.client.screen.CarriedPower.BarChange;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CarriedPowerTest {

  private static final Identifier DASH = id("dash");
  private static final Identifier SLAM = id("slam");
  private static final PowerBar BAR = PowerBar.EMPTY.with(0, DASH).with(1, SLAM);

  @Test
  @DisplayName("Dropping a power on a slot asks for it there, filled or empty")
  void dropsOnSlot() {
    final CarriedPower carried = CarriedPower.ofSkill(DASH);
    assertEquals(Optional.of(new BarChange(3, Optional.of(DASH))), carried.dropOn(BAR, 3));
    assertEquals(Optional.of(new BarChange(1, Optional.of(DASH))), carried.dropOn(BAR, 1));
  }

  @Test
  @DisplayName("Dropping one slot on another swaps their powers")
  void swaps() {
    final BarChange change = CarriedPower.ofSlot(DASH, 0).dropOn(BAR, 1).orElseThrow();
    assertEquals(
        PowerBar.EMPTY.with(0, SLAM).with(1, DASH),
        BAR.placed(change.slot(), change.skill().orElseThrow()));
  }

  @Test
  @DisplayName("Putting a power back where it is asks for nothing")
  void sameSlot() {
    assertEquals(Optional.empty(), CarriedPower.ofSlot(DASH, 0).dropOn(BAR, 0));
  }

  @Test
  @DisplayName("Dropping off the bar clears the slot it came from, and a power from the tree none")
  void dropsOff() {
    assertEquals(
        Optional.of(new BarChange(1, Optional.empty())), CarriedPower.ofSlot(SLAM, 1).dropOff());
    assertEquals(Optional.empty(), CarriedPower.ofSkill(SLAM).dropOff());
  }

  @Test
  @DisplayName("The keyboard starts at the power's own slot, else the first empty one, else slot 1")
  void firstSlot() {
    assertEquals(1, CarriedPower.ofSkill(SLAM).firstSlot(BAR));
    assertEquals(2, CarriedPower.ofSkill(id("new")).firstSlot(BAR));
    final PowerBar full = BAR.with(2, id("a")).with(3, id("b")).with(4, id("c"));
    assertEquals(0, CarriedPower.ofSkill(id("new")).firstSlot(full));
  }

  @Test
  @DisplayName("A power knows the slot it was lifted from")
  void isFrom() {
    assertTrue(CarriedPower.ofSlot(DASH, 0).isFrom(0));
    assertFalse(CarriedPower.ofSlot(DASH, 0).isFrom(1));
    assertFalse(CarriedPower.ofSkill(DASH).isFrom(0));
  }
}
