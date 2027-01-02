# Hud

The `hud` module (mod id `gb_hud`) holds parts drawn over the world. It is all client code and it sends no packets, so the mod decides when a part shows and what it shows.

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

## Stingers

A stinger is a short burst of animation and music at the top of the screen that marks a big moment, such as winning or reaching a milestone. The mod supplies the pictures, the tune, the text and the times. The library plays, places and draws them.

Describe one with `Stinger` and play it with `Stingers`, on the client thread:

```java
Stingers.play(
	Stinger.lasting(4.0)
		.withTune(MySounds.VICTORY)
		.withLayer(FilmStrip.once(Identifier.of("mymod", "textures/gui/victory/star.png"), 48, 16), 0.4)
		.withRibbon(new Ribbon(
			Identifier.of("mymod", "victory/ribbon"),
			Text.translatable("mymod.victory"),
			0xF3E0AE,
			1.1))
		.withLayer(FilmStrip.looping(Identifier.of("mymod", "textures/gui/victory/sparks.png"), 64, 20), 2.5)
		.withItems(List.of(new ItemStack(MyItems.TROPHY)), 2.0));
```

Nothing is sent over the network. The mod decides on its server who sees a stinger, sends those players its own packet, and calls `Stingers.play` in the packet's client receiver. Only that player hears the tune.

Every time is in seconds from the start of the stinger.

| Call | What it does |
| --- | --- |
| `Stinger.lasting(seconds)` | An empty stinger of that length. Everything in it fades out over its last 0.4 seconds |
| `withTune(sound)` | The sound event to play from the start, at the player's own volume for the Players category |
| `withLayer(strip, from)` | A picture that starts at `from` and stays until the end |
| `withLayer(strip, from, until)` | A picture that goes away at `until`, for one that another layer takes over from |
| `withRibbon(ribbon)` | A ribbon under the picture. It takes 0.3 seconds to open out from the middle |
| `withItems(stacks, from)` | Items that pop in to the right of the picture, as many as fit on the screen |

Each call returns another `Stinger` and leaves the first as it was, so a mod can keep a plain one and add to it. Layers are drawn in the order they are added. Those added after the ribbon go over it, and the rest go under it.

`FilmStrip` is a texture of square frames, one above the other, that plays at 10 frames a second. `once` holds its last frame and `looping` starts again. All layers share one middle point, and frames of up to 64 pixels fit above and behind the ribbon without leaving the screen.

`Ribbon` takes a GUI sprite, the text, the text's RGB colour and its start time. The sprite is drawn 22 GUI pixels high and as wide as the text plus 18 pixels at each end, so give it `nine_slice` scaling in its `.mcmeta` with borders of 18 on the left and right.

`Stingers.isPlaying()` says whether one is on, so a mod can hold back its own notices and screens until the end. It counts a stinger from any mod.

How a stinger behaves:

- One plays at a time for the whole game. A second one cuts the first and its tune, whichever mod played it.
- It follows real time, so the picture stays with the tune after a stutter, and it waits while the game is paused.
- It stays in the top third of the screen at every GUI scale, and shrinks when that is too small for it or when the ribbon is wider than the screen.
- It hangs below boss bars, as long as they leave it half of the top third, and stays there when one goes away.
- It takes no control from the player. F1 hides it while the tune plays on.
- It ends when the player leaves the world or server.

### Animation On A Mod's Own Screens

`FilmStrip` and `PlayClock` work on their own too, such as for a spinning coin beside a number that counts up. `PlayClock` counts real time and leaves out time spent paused:

```java
private final PlayClock clock = new PlayClock(Util::getMeasuringTimeMs);

clock.advance(client.isPaused());
COIN.draw(context, middleX, middleY, clock.seconds());
```

Call `advance` on every frame, and `restart` to count from 0 again. `FilmStrip.draw` draws nothing for a time below 0. The library has no counting number of its own: how it counts, sounds and looks belongs to the screen it is on.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
