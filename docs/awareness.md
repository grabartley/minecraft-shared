# Awareness

The `awareness` module (mod id `gb_awareness`) tracks how close each watcher is to noticing each player, and shows it on that player's screen. A watcher is an entity, such as a guard, or a block, such as a camera. The mod decides what raises awareness and what happens when a watcher notices someone. The module keeps the values, lets them fall, fires events, sends each player what they need, and draws the markers, wedges and sounds.

The rules come from HeistCraft's PRD, rows AWARE-1, AWARE-7, AWARE-8 and AWARE-12 to AWARE-19, PERF-14 and ART-8. The numbers in those rows live once, as constants in the classes named below, and are not repeated here.

The test server's `AwarenessFixtures` is a worked example. It registers one channel that players see and one with indicators off, and `AwarenessStoreGameTest`, `AwarenessSyncGameTest` and `AwarenessSightGameTest` prove them on a running server.

## Adding Awareness To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Nest the [`config`](config.md) module too, at the same version. Awareness keeps its client options in it.
3. Register a [channel](#channels) in the mod's main entrypoint.
4. Raise and lower awareness from the mod's own code, and listen to the [events](#events) the mod needs.
5. Add the two [options](#options) to the mod's settings screen if it has one.

## Values And States

Each pair of a watcher and a player has one value from 0 to `AwarenessLevel.MAX`. Its state follows from the value:

| State | When |
| --- | --- |
| Calm | The value is 0. The pair is forgotten. |
| Suspicious | Above 0 and rising, held, or still inside the quiet time |
| Searching | Above 0 and falling |
| Alerted | `AwarenessLevel.MAX` |

A value starts to fall once no `add` or `set` has raised it or set it again for the channel's quiet time and any hold has run out. It then falls at the channel's rate until it reaches 0. `FallRule.of(quietTicks, fallPerSecond)` sets both, so each mod passes its own numbers.

## Channels

A channel is one mod's set of watchers, with its own fall rule. Register it once, in `onInitialize`:

```java
public static final AwarenessChannel GUARDS =
		AwarenessChannel.builder(Identifier.of(MOD_ID, "guards"), FallRule.of(QUIET_TICKS, FALL_PER_SECOND))
				.seeThrough(MyTags.SEE_THROUGH)
				.indicators(server -> MyConfig.indicatorsOn(server))
				.register();
```

- `seeThrough` names a block tag that does not hide a marker from the camera, such as glass. Without it, any block with a collision shape hides it.
- `indicators` is the server switch. When it returns false, nothing from this channel is sent to players, but the values are still kept, so the mod's own rules still work. HeistCraft's `awarenessIndicators` setting plugs in here.
- Registering two channels with the same id fails.

Watchers are named with `Watcher.of(entity)` or `Watcher.of(world, pos)`. A channel's calls all take a watcher and a `ServerPlayerEntity`:

| Call | What it does |
| --- | --- |
| `add(watcher, player, amount)` | Raises the value by an amount of 0 or more |
| `set(watcher, player, value)` | Sets the value, clamped to 0 to `MAX`. A value below `MAX` ends any hold. Setting a lower value does not restart the quiet time. |
| `hold(watcher, player, ticks)` | Sets `MAX` and holds it there for a time. A shorter hold never cuts a longer one. |
| `holdUntilReleased(watcher, player)` | Sets `MAX` and holds it until `release` |
| `release(watcher, player)` | Ends a hold. The value then falls after the quiet time. |
| `clear(watcher)`, `clear(watcher, player)` | Forgets a watcher, or one pair |
| `value`, `state`, `held` | Reads one pair |
| `highest(watchers, player)` | The highest value any of a group of watchers holds of the player |

A watcher entity that is removed from the world for good, such as one that dies or is discarded, is forgotten in every channel. A player who leaves is forgotten in every channel. Everything is cleared when the server stops.

## Events

`AwarenessEvents` has three Fabric events. Each fires once for each pair that crosses it on the way up, with the channel, the watcher and the player:

| Event | Fires when the value |
| --- | --- |
| `NOTICED` | Rises above 0 |
| `HALF_WAY` | Reaches `AwarenessLevel.HALF` from below |
| `ALERTED` | Reaches `AwarenessLevel.MAX` from below |

## What Players Get

Each player gets only the watchers in range of them, in the same dimension, from channels with indicators on. Entities are sent by entity id and blocks by position. Values are rounded down, but anything above 0 is sent as at least 1. The server sends only what changed, no more often than `AwarenessSync.INTERVAL_TICKS`, and removes a watcher that falls to 0, dies, unloads or leaves range, every watcher when the player changes dimension, and every watcher of a channel whose indicators are turned off. If two channels track the same watcher, the higher one is sent. A player without the module installed is sent nothing. The rules are in `SyncSnapshot`, `WatcherResolver`, `SentValue` and `AwarenessSync`.

On that player's screen:

- A marker over each watcher close enough and in plain sight of the camera: an amber diamond that fills from the bottom while suspicious, the diamond with a question mark while searching, and a red exclamation mark that pops in when alerted. A block watcher's marker sits in front of the face its block faces, or above it if it has no facing. See `MarkerLook` and `MarkerHud`.
- A wedge around the crosshair for each watcher, pointing to it and growing with the value. A chevron in the wedge points up or down when the watcher is well above or below. The highest values are shown first, then the nearest. See `WedgeGeometry`, `WedgeLook`, `WedgeOrder` and `WedgeHud`.
- A tick when a watcher first notices, a tone while any value is between half and full, and a sting on alert, heard only by that player in the Hostile volume. See `AwarenessSoundPlayer`.

Markers and wedges hide with the HUD (F1) and while the debug screen is open, and fade out when a watcher is removed.

## Options

Each player picks whether they see markers and wedges. Both are on by default. They are client settings of the `config` module, kept in `config/gb_awareness/client.json` and never sent to the server, so they are the same whichever of our mods is installed.

- In game: `/awareness hud awarenessMarkers <true|false>` and `/awareness hud awarenessWedges <true|false>`.
- A mod's settings screen reads and sets them with `AwarenessOptions.markers()`, `setMarkers(shown)`, `wedges()` and `setWedges(shown)`, labelled with the module's `config.gb_awareness.hud` keys.

## Lang Keys

The module ships its option labels and sound subtitles in 7 languages. A mod rewords any of them by adding the same keys to its own `assets/gb_awareness/lang/` files.
