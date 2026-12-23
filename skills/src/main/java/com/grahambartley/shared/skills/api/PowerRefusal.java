package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.SkillsModule;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record PowerRefusal(Identifier id) {

  public static final PowerRefusal NO_POWER = own("no_power");
  public static final PowerRefusal NOT_ON_BAR = own("not_on_bar");
  public static final PowerRefusal UNKNOWN_SLOT = own("unknown_slot");
  public static final PowerRefusal DEAD = own("dead");
  public static final PowerRefusal SPECTATOR = own("spectator");
  public static final PowerRefusal COOLING_DOWN = own("cooling_down");
  public static final PowerRefusal BUSY = own("busy");
  public static final PowerRefusal INTERRUPTED = own("interrupted");

  public String translationKey() {
    return id.toTranslationKey("power_refusal");
  }

  public Text text() {
    return Text.translatable(translationKey());
  }

  private static PowerRefusal own(final String path) {
    return new PowerRefusal(SkillsModule.id(path));
  }
}
