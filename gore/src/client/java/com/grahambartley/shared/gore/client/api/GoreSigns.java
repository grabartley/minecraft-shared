package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Wounds;
import com.grahambartley.shared.gore.client.hud.GoreSignsHud;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class GoreSigns {

  static final Identifier BLEEDING = Gore.id("hud/bleeding");
  static final String BLEEDING_TEXT = Gore.MOD_ID + ".bleeding.sign";
  private static final String LOST_PART_TEXT = Gore.MOD_ID + ".lost_part.sign.";

  private GoreSigns() {}

  public static void handOver() {
    GoreSignsHud.handOver();
  }

  public static List<GoreSign> of(final PlayerEntity player) {
    final BodyState body = Bodies.state(player);
    return of(
        Wounds.bleeding(player),
        body,
        (part, text) ->
            GoreClientEvents.SIGN_TEXT.invoker().text(player, part, body.parts().get(part), text));
  }

  static List<GoreSign> of(
      final boolean bleeding,
      final BodyState body,
      final BiFunction<BodyPart, Text, Text> lostText) {
    final List<GoreSign> signs = new ArrayList<>();
    if (bleeding) {
      signs.add(new GoreSign(BLEEDING, Text.translatable(BLEEDING_TEXT)));
    }
    for (final BodyPart part : body.missingParts()) {
      signs.add(new GoreSign(sprite(part), lostText.apply(part, name(part))));
    }
    return List.copyOf(signs);
  }

  private static Identifier sprite(final BodyPart part) {
    return Gore.id("hud/lost_" + part.asString());
  }

  private static Text name(final BodyPart part) {
    return Text.translatable(LOST_PART_TEXT + part.asString());
  }
}
