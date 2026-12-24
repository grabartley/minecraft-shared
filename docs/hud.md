# Hud

The `hud` module (mod id `gb_hud`) holds parts drawn over the world. It is all client code: it sends no packets and keeps no state, so the mod decides when a part shows and what it shows.

Mods import only from `com.grahambartley.shared.hud.client.api`. Every other package is internal and can change in any release.

## A Ring That Fills

`FillRing` is a ring that fills clockwise from the top, for an action a player holds a key to finish. Draw it from a HUD callback, on every frame it should show:

```java
HudRenderCallback.EVENT.register((context, counter) -> {
	final GameOptions options = MinecraftClient.getInstance().options;
	if (hold.active() && !options.hudHidden && options.getPerspective().isFirstPerson()) {
		FillRing.CROSSHAIR.drawRoundCrosshair(context, hold.progress(counter.getTickDelta(false)));
	}
});
```

The mod decides when the ring shows, so it also decides whether to draw it in third person, where Minecraft draws no crosshair.

| Call | What it does |
| --- | --- |
| `CROSSHAIR` | A white ring of radius 21 and thickness 2. It sits outside Minecraft's crosshair and the attack indicator under it, and inside the wedges the [`awareness`](awareness.md) module draws at radius 36 |
| `new FillRing(radius, thickness, fillColour, trackColour, edgeColour)` | A ring of another size or in other colours. Sizes are in GUI pixels, colours are ARGB. The thickness is measured inward from the radius, and a 1 pixel edge goes round both sides so the ring shows on bright and dark ground |
| `withFill(colour)` | The same ring with another fill colour |
| `drawRoundCrosshair(context, progress)` | Draws it centred on the middle pixel of Minecraft's crosshair |
| `draw(context, x, y, progress)` | Draws it centred on a GUI pixel |

`progress` runs from 0, empty, to 1, full. A value outside that is drawn as the nearer of the two.

The ring is drawn in whole GUI pixels, like the crosshair, so it grows with the GUI scale.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
