package com.grahambartley.shared.config.edit;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import net.minecraft.text.Text;

public record Problem(DeclaredSetting<?> setting, Text reason) {

  public Text message() {
    return Text.translatable(Config.key("reason.setting"), setting.label(), reason);
  }
}
