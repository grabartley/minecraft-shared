package com.grahambartley.shared.gore.client.hud;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.body.BodyPart;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class LostPartSigns {

  static final String SIGN = Gore.MOD_ID + ".lost_part.sign.";

  private LostPartSigns() {}

  public static Identifier sprite(final BodyPart part) {
    return Gore.id("hud/lost_" + part.asString());
  }

  public static Text name(final BodyPart part) {
    return Text.translatable(SIGN + part.asString());
  }
}
