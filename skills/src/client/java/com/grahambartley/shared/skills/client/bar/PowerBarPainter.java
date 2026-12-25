package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarSpot;
import com.grahambartley.shared.skills.client.api.PowerMark;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.power.Cooldown;
import com.grahambartley.shared.skills.power.PlayerCooldowns;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;

record PowerBarPainter(
    DrawContext context, TextRenderer text, SkillPool page, PowerBarLook look, PowerBarSpot spot) {

  private static final int SLOT = PowerBarLook.SLOT_SIZE;
  private static final int ICON = PowerBarLook.ICON_SIZE;
  private static final int INSET = (SLOT - ICON) / 2;
  private static final int SIGN_HEIGHT = PowerBarLook.PAGE_SIGN_HEIGHT;
  private static final int SIGN_GAP = 1;

  void slot(final ClientPlayerEntity player, final int slot, final Optional<Identifier> power) {
    final int x = spot.slotX(slot);
    final int y = spot.slotY(slot);
    final PowerMark mark = power.map(id -> look.marks().of(player, id)).orElse(PowerMark.NONE);
    tint(mark.slotTint());
    context.drawGuiTexture(power.isPresent() ? look.slot() : look.emptySlot(), x, y, SLOT, SLOT);
    tint(PowerMark.NO_TINT);
    power
        .flatMap(id -> SkillData.of(player.getWorld()).skill(id))
        .ifPresent(skill -> power(player, skill, power.get(), mark, x + INSET, y + INSET));
    SmallText.draw(
        context,
        text,
        KeyLabel.of(SkillKeys.power(slot)),
        x + INSET - 1,
        y + INSET - 1,
        look.keyColour());
  }

  static int signY(final PowerBarSpot spot) {
    return spot.y() - SIGN_HEIGHT - SIGN_GAP;
  }

  void pageSign(final int page, final int pages) {
    final int x = spot.x();
    final int y = signY(spot);
    context.drawGuiTexture(look.pageSign(), x, y, SLOT, SIGN_HEIGHT);
    SmallText.draw(
        context,
        text,
        "[" + KeyLabel.of(SkillKeys.page()) + "]",
        x + INSET,
        y + INSET,
        look.keyColour());
    final String shown = page + "/" + pages;
    SmallText.draw(
        context,
        text,
        shown,
        x + SLOT - INSET - SmallText.width(text, shown),
        y + INSET,
        look.secondsColour());
  }

  private void power(
      final ClientPlayerEntity player,
      final Skill skill,
      final Identifier id,
      final PowerMark mark,
      final int x,
      final int y) {
    tint(mark.tint());
    SkillIcon.draw(context, skill.icon(), x, y);
    tint(PowerMark.NO_TINT);
    final SlotSweep sweep =
        PlayerCooldowns.of(player, id)
            .filter(cooldown -> !page.isFree(player, id))
            .map(cooldown -> SlotSweep.of(cooldown, player.getWorld().getTime()))
            .orElse(SlotSweep.READY);
    if (sweep.ready()) {
      context.drawTextWithShadow(
          text,
          mark.text(),
          x + ICON + 1 - text.getWidth(mark.text()),
          y + ICON / 2 + 1,
          mark.textColour());
      return;
    }
    RenderSystem.enableBlend();
    RenderSystem.defaultBlendFunc();
    context.drawGuiTexture(
        look.cooldown(), ICON, ICON, 0, sweep.top(), x, y + sweep.top(), ICON, sweep.rows());
    RenderSystem.disableBlend();
    context.drawCenteredTextWithShadow(
        text, Integer.toString(sweep.seconds()), x + ICON / 2, y + 4, look.secondsColour());
  }

  private void tint(final int colour) {
    context.setShaderColor(
        (colour >> 16 & 0xFF) / 255.0F,
        (colour >> 8 & 0xFF) / 255.0F,
        (colour & 0xFF) / 255.0F,
        1.0F);
  }

  record SlotSweep(int rows, int seconds) {

    static final SlotSweep READY = new SlotSweep(0, 0);

    static SlotSweep of(final Cooldown cooldown, final long now) {
      final int ticks = cooldown.ticksLeft(now);
      return ticks == 0
          ? READY
          : new SlotSweep(
              Math.max(1, Math.round(PowerBarLook.ICON_SIZE * cooldown.share(now))),
              Math.ceilDiv(ticks, SharedConstants.TICKS_PER_SECOND));
    }

    boolean ready() {
      return seconds == 0;
    }

    int top() {
      return PowerBarLook.ICON_SIZE - rows;
    }
  }
}
