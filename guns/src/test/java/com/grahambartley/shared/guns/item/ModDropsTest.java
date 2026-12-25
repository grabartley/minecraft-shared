package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ModDropsTest {

  private static TranslatableTextContent reason(final List<Text> guns) {
    final ItemStack mod = new ItemStack(TestItems.SUPPRESSOR);
    return (TranslatableTextContent) ModDrops.reason(mod, guns).getContent();
  }

  @Test
  @DisplayName("a refused mod names every gun it does fit")
  void namesGuns() {
    final TranslatableTextContent reason = reason(List.of(Text.of("Pistol"), Text.of("Rifle")));
    assertEquals(GunTooltip.PREFIX + "mod_refused", reason.getKey());
    assertEquals("Pistol, Rifle", ((Text) reason.getArgs()[1]).getString());
  }

  @Test
  @DisplayName("a refused mod that fits no gun says so")
  void fitsNothing() {
    assertEquals(GunTooltip.PREFIX + "mod_fits_nothing", reason(List.of()).getKey());
  }
}
