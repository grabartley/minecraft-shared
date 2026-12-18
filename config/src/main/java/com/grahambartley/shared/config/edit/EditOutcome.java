package com.grahambartley.shared.config.edit;

import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.List;
import net.minecraft.text.Text;

public sealed interface EditOutcome {

  record Accepted(ConfigValues values, List<Setting<?>> changed) implements EditOutcome {

    public Accepted {
      changed = List.copyOf(changed);
    }
  }

  record Rejected(Text reason) implements EditOutcome {}
}
