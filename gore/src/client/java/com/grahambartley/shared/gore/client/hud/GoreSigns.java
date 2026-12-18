package com.grahambartley.shared.gore.client.hud;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class GoreSigns {

  static final Identifier BLEEDING = Gore.id("hud/bleeding");
  static final String BLEEDING_TEXT = Gore.MOD_ID + ".bleeding.sign";

  private static volatile boolean handedOver;

  private GoreSigns() {}

  public static void handOver() {
    handedOver = true;
  }

  static boolean handedOver() {
    return handedOver;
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
      signs.add(
          new GoreSign(LostPartSigns.sprite(part), lostText.apply(part, LostPartSigns.name(part))));
    }
    return List.copyOf(signs);
  }
}
