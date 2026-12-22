# Awareness

The `awareness` module (mod id `gb_awareness`) tracks how close each watcher is to noticing each player, and shows it on that player's screen. A watcher is an entity, such as a guard, or a block, such as a camera. The mod decides what raises awareness and what happens when a watcher notices someone. The module keeps the values, lets them fall, fires events, sends each player what they need, and draws the markers, wedges and sounds.

The rules come from HeistCraft's PRD, rows AWARE-1 to AWARE-3, AWARE-5, AWARE-7 to AWARE-10, AWARE-12 to AWARE-19, PERF-14, ART-8 and LINK-7. The numbers in those rows live once, as constants in the classes named below, and are not repeated here.

Mods use only the `api` package. Everything else, including `ChannelTables` and the `level` and `network` packages, is internal and can change in any release. Changing values outside a channel would skip its events.

The test server's `AwarenessFixtures` is a worked example. It registers three channels:

- `shown`, which players see. It lets sight through its tag and treats cobwebs as its own blocker.
- `hidden`, with indicators off.
- `switchable`, whose indicators a test turns off and back on.

`AwarenessStoreGameTest`, `AwarenessSyncGameTest` and `AwarenessSightGameTest` prove them on a running server.

## Adding Awareness To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Nest the [`config`](config.md) module too, at the same version. Awareness keeps its client options in it.
3. Register a [channel](#channels) in the mod's main entrypoint.
4. Raise and lower awareness from the mod's own code, using [sight and notice](#sight-and-notice) for what a watcher sees, and listen to the [events](#events) the mod needs.
5. Add the two [options](#options) to the mod's settings screen if it has one.

## Values And States

Each pair of a watcher and a player has one value from 0 to `AwarenessChannel.MAX`. Its state follows from the value:

| State | When |
| --- | --- |
| Calm | The value is 0. The pair is forgotten. |
| Suspicious | Above 0 and rising, held, or still inside the quiet time |
| Searching | Above 0 and falling |
| Alerted | `AwarenessChannel.MAX` |

The quiet time restarts whenever an `add`, `set` or hold leaves the value above 0 and no lower than it was, so even `add` of 0 restarts it. A value starts to fall once the channel's quiet time has passed since then and any hold has run out. It then falls at the channel's rate until it reaches 0. `FallRule.of(quietTicks, fallPerSecond)` sets both, so each mod passes its own numbers.

## Channels

A channel is one mod's set of watchers, with its own fall rule. Register it once, in `onInitialize`:

```java
public static final AwarenessChannel GUARDS =
		AwarenessChannel.builder(Identifier.of(MOD_ID, "guards"), FallRule.of(QUIET_TICKS, FALL_PER_SECOND))
				.seeThrough(MyTags.SEE_THROUGH)
				.blocksSight((world, from, to) -> MySmoke.crosses(world, from, to))
				.indicators(server -> MyConfig.indicatorsOn(server))
				.register();
```

- `seeThrough` names a block tag that does not hide a marker from the camera, such as glass. Without it, any block whose collision shape the line crosses hides it.
- `blocksSight` adds the mod's own rule for what else hides a marker, such as a smoke cloud. Markers run it on the client, so there it can only use what the client knows.
- `clearLine(world, from, to)` is the whole test: no block in the way except the see-through ones, and nothing the mod's rule blocks. Markers use it from the camera, and a mod can use it on the server for its own watchers' sight so both agree.
- `castLine(world, from, to)` casts the block part of that line and returns where it stopped, for a mod that needs the point a look ends at rather than a yes or no. It checks blocks and the see-through tag only. It does not run the `blocksSight` rule, so a mod that cares about smoke there checks it itself.
- Both use each block's collision shape, not the shape the camera passes through. So glass, panes and tinted glass block sight unless the tag names them, and a fence blocks up to its full 1.5 block height. This is on purpose: a mod chooses what its watchers see through.
- `indicators` is the server switch. When it returns false, nothing from this channel is sent to players, but the values are still kept, so the mod's own rules still work. HeistCraft's `awarenessIndicators` setting plugs in here.
- Registering two channels with the same id fails.

Watchers are named with `Watcher.of(entity)` or `Watcher.of(world, pos)`. A channel's calls all take a watcher and a `ServerPlayerEntity`:

| Call | What it does |
| --- | --- |
| `add(watcher, player, amount)` | Raises the value by an amount of 0 or more |
| `set(watcher, player, value)` | Sets the value, clamped to 0 to `MAX`. A value below `MAX` ends any hold. Setting a lower value does not restart the quiet time. |
| `hold(watcher, player, ticks)` | Sets `MAX` and holds it there for a time. A shorter hold never cuts a longer one. |
| `alert(watcher, player)` | Sets `MAX` and holds it for `ALERT_HOLD_TICKS`, for something that alerts at once, such as a blow |
| `holdUntilReleased(watcher, player)` | Sets `MAX` and holds it until `release` |
| `release(watcher, player)` | Ends a hold. The value falls once the quiet time since it was last raised has passed, which can be at once. |
| `clear(watcher)`, `clear(watcher, player)` | Forgets a watcher, or one pair |
| `value`, `state`, `held` | Reads one pair |
| `highest(watchers, player)` | The highest value any of a group of watchers holds of the player |
| `saw(watcher, player, at)` | Records where the watcher last saw the player, and the value then. A watcher at `MAX` is held there for `ALERT_HOLD_TICKS` more, so calling it on every scan that sees the player keeps it alerted while it sees them and for 10 seconds after. Does nothing for a calm pair. Call it after this scan's `add` or `set`, so the hold and the recorded value use the new value. |
| `lastSighting(watcher, player)` | Where and when the watcher last saw the player, and the value then |
| `inSight(watcher, player)` | Whether the last sighting was within one scan, `SCAN_INTERVAL_TICKS` |
| `searches(watcher, player)` | Whether the watcher lost sight of the player while at `AwarenessChannel.HALF` or more, and is still above 0 |
| `searchesAnyone(watcher, world)` | Whether the watcher `searches` any player in that world |
| `playersOf(watcher)` | Every player the watcher is aware of |
| `playersIn(watcher, world)` | The players the watcher is aware of who are online in that world |
| `forgetUnalerted(watcher)` | Forgets every player the watcher is not alerted to, as a blinded watcher does |

A watcher entity that is removed from the world for good, such as one that dies or is discarded, is forgotten in every channel. A player who leaves is forgotten in every channel. Everything is cleared when the server stops.

## Sight And Notice

These pieces work out what a watcher sees and how fast it notices. Each mod decides which watchers look, what draws their notice and what happens next, and scans its watchers every `AwarenessChannel.SCAN_INTERVAL_TICKS`. That interval is part of the contract: `inSight` counts a sighting as current for that long, so a mod that scans less often makes its watchers lose sight between scans.

- `Gaze` is where a watcher looks from: its eyes, head yaw and pitch. `Gaze.of(entity)` reads them from a living entity. A block watcher builds one from its lens.
- `ViewCone` is how far round and up or down it sees. `ViewCone.EYES` is 80° either side and 60° up or down. `ViewCone.LENS` is 30° each way, for a camera.
- `SightRange` holds the ranges: `FULL`, `NIGHT`, `SNEAKING` and `INVISIBLE`. `SightRange.of(base, player)` gives the shortest that applies to a player, or `FULL` if they glow. `nightOutdoors(world, eye)` says whether a watcher's eyes see the sky between `NIGHT_FROM` and `NIGHT_UNTIL`, for a mod whose watchers see less far at night.
- `WatcherSight.player(channel, gaze, cone, player, range)` sees a player when their eyes or feet are in range, inside the cone and on a clear line by the channel's `clearLine`. Creative and spectator players are never seen. It returns a `Sighting` with the point seen, its distance and how far off centre it was. `WatcherSight.point` does the same for a thing, and `WatcherSight.path` for any point along a line, such as a tracer's path, in steps of `PATH_STEP`. It casts the line in the player's world, so the caller only passes a player in the watcher's world.
- `NoticeRate.perSecond(sighting, range, light)` is how fast awareness fills: 100 divided by a reaction time from `QUICKEST_SECONDS` at a quarter of the range to `SLOWEST_SECONDS` at the whole of it, halved more than `OFF_CENTRE_DEGREES` off centre, and halved again at `DARK_LIGHT` or less. `NoticeRate.over(perSecond, ticks)` turns a rate into an amount for one scan. `NoticeRate.lightAt(world, playerEye)` reads the light at the player's eyes as mob spawning does: the larger of the block light and the sky light less the sky darkening.

A mod that wants its watchers to search adds `AwarenessSearchGoal` to a mob with a `SearchPlan`, which names the mob's home and whether it follows a player it is alerted to. The goal starts when the watcher `searches` a player, walks to the last sighting, looks four ways 90° apart for 1.25 seconds each, then walks home. Seeing the player again ends it, even on the way home, and losing them again at `HALF` or more starts a new search from the new spot. A path that runs out short of the spot or of home, or finds no way at all, counts as arriving, so a watcher that cannot reach the spot looks around where it stands. While alerted to a player it follows, the goal walks to them while it sees them and to where it last saw them while it does not, and searches from there once its awareness falls below `MAX`. A watcher only follows or searches for a player it has a last sighting of, so an alert from something it did not see, such as an unseen blow, does neither. The steps are in `SearchRoutine`. A mob with a brain, such as a villager, can be turned to face a spot with `WatcherLook.face`. `WatcherLook.faceWhileSearching(channel, mob, player)` turns a mob that `searches` a player to face where it last saw them, for watchers that look rather than walk.

## Events

`AwarenessEvents` has three Fabric events for crossings. Each fires once for each pair that crosses it on the way up, with the channel, the watcher and the player:

| Event | Fires when the value |
| --- | --- |
| `NOTICED` | Rises above 0 |
| `HALF_WAY` | Reaches `AwarenessChannel.HALF` from below |
| `ALERTED` | Reaches `AwarenessChannel.MAX` from below |

`WATCHER_REMOVED` fires with the watcher when an entity is removed for good, such as on death or discard, after every channel has forgotten it. A mod that keeps its own state per watcher clears it there. It fires for every entity removed for good, arrows and dropped items too, not only those a channel tracks, so a listener ignores watchers it does not know. It does not fire when a chunk unloads, and never for a block watcher, so a mod clears a block watcher's state itself when its block breaks.

## What Players Get

Each player gets only the watchers in range of them, in the same dimension, from channels with indicators on. Entities are sent by entity id and blocks by position, each with the block its eyes are in. A player with a short render distance has no entity for a far guard, so its wedge uses that block instead. Moving to another block counts as a change. An entry also says which thresholds the value crossed since the last send: above 0, half and full. The client plays its sounds only when it went above 0 or reached full, not when a watcher that was already alerted walks into range. Values are rounded down, but anything above 0 is sent as at least 1. The server sends only what changed, no more often than `AwarenessSync.INTERVAL_TICKS`, and removes a watcher that falls to 0, dies, unloads or leaves range, every watcher when the player changes dimension, and every watcher of a channel whose indicators are turned off. If two channels track the same watcher, the higher one is sent, with the crossings of both. A player without the module installed is sent nothing. The rules are in `SyncSnapshot`, `SyncPlan`, `WatcherResolver`, `SentValue` and `AwarenessSync`.

On that player's screen:

- A marker over each watcher close enough and in plain sight of the camera, coloured by its state: a yellow diamond that fills with yellow from the bottom while suspicious, an orange diamond with a white question mark while searching, and a red exclamation mark that pops in when alerted. It is drawn 1.5 times the size of its 9 by 12 pixel art, rounded so each art pixel covers whole screen pixels. Its bottom tip sits on a point above the watcher's head, so a bigger marker never covers the head. A block watcher's point is in front of the face its block faces, or above it if it has no facing. See `MarkerLook`, `AwarenessColours` and `MarkerHud`.
- A wedge around the crosshair for each watcher, pointing to it and growing with the value, in the same colours as the markers. A chevron in the wedge points up or down when the watcher is well above or below. The highest values are shown first, then the nearest. See `WedgeGeometry`, `WedgeLook`, `WedgeOrder` and `WedgeHud`.
- A tick when a watcher first notices, at most once every 3 seconds per watcher, a tone while any value is between half and full, and a sting when a watcher becomes alerted, heard only by that player in the Hostile volume. See `AwarenessSoundPlayer`.

Markers and wedges hide with the HUD (F1) and while the debug screen is open, and fade out when a watcher is removed.

## Options

Each player picks whether they see markers and wedges. Both are on by default. They are client settings of the `config` module, kept in `config/gb_awareness/client.json` and never sent to the server, so they are the same whichever of our mods is installed.

- In game: `/awareness hud awarenessMarkers <true|false>` and `/awareness hud awarenessWedges <true|false>`.
- On a screen: `ConfigScreen.create(AwarenessConfig.SPEC, parent)` from the `config` module shows both, labelled with the module's `config.gb_awareness.hud` keys. Code reads them with `ClientConfigs.value(AwarenessConfig.MARKERS)` and `ClientConfigs.value(AwarenessConfig.WEDGES)`.

## Lang Keys

The module ships its option labels and sound subtitles in 7 languages. A mod rewords any of them by adding the same keys to its own `assets/gb_awareness/lang/` files.
