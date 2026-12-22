package com.grahambartley.shared.animation.client.play;

public enum PlayedBy {
  SERVER,
  THIS_CLIENT;

  boolean mayStop(final PlayedBy starter) {
    return this == THIS_CLIENT || starter == SERVER;
  }
}
