package com.grahambartley.shared.config.edit;

import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import net.minecraft.text.Text;

public sealed interface EditOutcome {

  record Accepted(SettingValues values, List<DeclaredSetting<?>> changed) implements EditOutcome {

    public Accepted {
      changed = List.copyOf(changed);
    }
  }

  record Rejected(Text reason) implements EditOutcome {}
}
