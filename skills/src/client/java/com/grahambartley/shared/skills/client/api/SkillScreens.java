package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.screen.OpenTabs;

public final class SkillScreens {

  private SkillScreens() {}

  public static boolean open() {
    return OpenTabs.show();
  }

  public static boolean open(final SkillPool pool) {
    return OpenTabs.show(pool);
  }
}
