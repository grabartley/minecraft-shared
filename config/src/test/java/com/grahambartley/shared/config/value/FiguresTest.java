package com.grahambartley.shared.config.value;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FiguresTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("decimals drop trailing zeros and never use exponent notation")
  void decimals() {
    assertEquals("0", Figures.decimal(-0.0));
    assertEquals("0.5", Figures.decimal(0.50));
    assertEquals("40", Figures.decimal(40.0));
    assertEquals("0.0001", Figures.decimal(0.0001));
    assertEquals("10000000", Figures.decimal(1.0E7));
  }

  @Test
  @DisplayName("a word unit wraps the whole range and an attached unit sits on each number")
  void ranges() {
    assertEquals("1 to 600 ticks", Figures.range("1", "600", SettingUnit.TICKS).getString());
    assertEquals("0% to 100%", Figures.range("0", "100", SettingUnit.PERCENT).getString());
    assertEquals("1 to 5", Figures.range("1", "5", SettingUnit.NONE).getString());
  }

  @Test
  @DisplayName("hint lines read like the issue examples")
  void hints() {
    assertEquals(
        "1 to 600 ticks, default 40",
        Figures.rangeHint(Figures.range("1", "600", SettingUnit.TICKS), "40", SettingUnit.TICKS)
            .getString());
    assertEquals(
        "0% to 100%, default 90%",
        Figures.rangeHint(Figures.range("0", "100", SettingUnit.PERCENT), "90", SettingUnit.PERCENT)
            .getString());
    assertEquals("Default Owner only", Figures.defaultHint(Text.literal("Owner only")).getString());
  }

  @Test
  @DisplayName("a single figure carries its unit and a range problem uses the same range words")
  void figures() {
    assertEquals("16 blocks", Figures.figure("16", SettingUnit.BLOCKS).getString());
    assertEquals("7 days", Figures.figure("7", SettingUnit.DAYS).getString());
    assertEquals("16", Figures.figure("16", SettingUnit.NONE).getString());
    assertEquals("16", Figures.bare("16", SettingUnit.BLOCKS).getString());
    assertEquals(
        "Must be 1 to 32 chunks",
        Figures.outOfRange(Figures.range("1", "32", SettingUnit.CHUNKS)).getString());
  }

  @Test
  @DisplayName("a range with no top names its lowest figure with the unit")
  void atLeast() {
    assertEquals("2 or more blocks", Figures.atLeast("2", SettingUnit.BLOCKS).getString());
    assertEquals("2 or more", Figures.atLeast("2", SettingUnit.NONE).getString());
    assertEquals("2% or more", Figures.atLeast("2", SettingUnit.PERCENT).getString());
    assertEquals(
        "2 or more blocks, default 5",
        Figures.rangeHint(Figures.atLeast("2", SettingUnit.BLOCKS), "5", SettingUnit.BLOCKS)
            .getString());
  }
}
