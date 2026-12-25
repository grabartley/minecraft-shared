# Gametest

The `gametest` module (mod id `gb_gametest`) makes players for gametests. Each player is a real server player connected to the test server, so packets, screen handlers, networking channels and attachments behave as they do in a game. Every mod builds its test players with it, so they all behave the same way. It also runs the tasks a gametest schedules [on time and in order](#scheduled-tasks).

It is for gametests only. A mod never nests it in its jar, and `verifyNoBundledMods` fails a mod jar that does.

`test-server` runs the module's own gametests, in `com.grahambartley.shared.testserver.gametest`. They are a worked example of every helper.

## Gametests In A Mod

A mod keeps its gametests, their helpers and their structures in `src/gametest`, so players never download them:

```
src/gametest/java
src/gametest/resources/fabric.mod.json
src/gametest/resources/data/<namespace>/gametest/structure
```

The plugin builds that folder as a mod of its own, which only `runGametest` and `runGametestServer` load beside the real one. Its `fabric.mod.json` has its own id, such as `volley_gametest`, and lists the test classes:

```json
{
	"schemaVersion": 1,
	"id": "volley_gametest",
	"version": "${version}",
	"environment": "*",
	"entrypoints": {
		"fabric-gametest": ["com.grahambartley.volley.gametest.BowGameTest"]
	},
	"depends": {
		"volley": "*"
	}
}
```

The gametests can use the mod's `main` code and its dependencies. The mod's code cannot use the gametests. Unit tests in `src/test` can use them, to test their helpers. `gradle-plugin/test-mod` is a worked example.

## Adding It To A Mod

Add the module for the gametests only:

```groovy
dependencies {
	modGametestImplementation "com.grahambartley.shared:gametest:${shared_version}"
}
```

Do not list it under `depends` in the mod's own `fabric.mod.json`, and do not nest it with `include`.

## Joining A Player

`TestPlayers.join` connects a player at a position relative to the test structure and returns it:

```java
ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 1, 2));
```

A `TestPlayerSpec` sets anything more:

```java
ServerPlayerEntity player =
	TestPlayers.join(
		context,
		TestPlayerSpec.at(new BlockPos(2, 1, 2))
			.facing(Direction.EAST)
			.creative()
			.operator()
			.declaring(MyPayload.ID.id()));
```

| Spec | What it does |
| --- | --- |
| `at(BlockPos)` | Stands the player on the bottom centre of that block |
| `at(Vec3d)` | Stands the player at that exact point |
| `facing(yaw, pitch)`, `facing(Direction)` | Faces the player. Yaw turns with the structure's rotation |
| `named(String)` | Names the player, 1 to 16 characters. Without it, players are named `gb-test-1`, `gb-test-2` and so on. The host's name is refused, since an integrated server stops when the host leaves. A dedicated server has no host |
| `withId(UUID)` | Gives the player a fixed id, for example to load saved data. Joining with an id already on the server is refused |
| `inGameMode(GameMode)`, `creative()` | Sets the game mode. Players join in survival by default |
| `operator()` | Makes the player an operator. The entry goes in the server's operator list in memory and is never written to `ops.json` |
| `declaring(Identifier...)` | Declares the client's networking channels as it joins, before any join event runs |
| `withoutJoinProtection()` | Lets the player take damage from the first tick |
| `withoutPlayerTick()` | Stops the player tick described below. Actions added with `beforeEachTick` still run. It can't be combined with `movingLikeItsClient()`, which needs the tick |
| `movingLikeItsClient()` | Moves the player as its client would, described below |

A player that joins:

- has the same 60 ticks of join protection as a real player. `TestPlayers.READY` is 60: the player can take damage from 60 ticks after it joins.
- runs the player tick each game tick, as a connected client does. It runs at the start of the server tick, before the world ticks and before the test's own tasks, so a test always sees the same order. `TestPlayers.beforeEachTick` adds work that runs just before it, unless the player moves like its client, described below.
- leaves when its test passes, fails or is retried, before the next batch starts, even if it respawned. Leaving is a real disconnect: Fabric's disconnect event fires and the other players see the left message.

In a game the client moves the player and the server only checks it. A test player has no client, so a push the server sends does nothing to it. `movingLikeItsClient()` adds the missing half for tests about pulls, knockback and falls. Each tick the player takes the last velocity the server sent it, or the throw of a blast, moves by it, falls, stops at blocks, slides up onto slabs and stairs, lands, and reports where it is. Its speed drops as the game's own does: by the slipperiness of the block it stands on, less in the air, and with Slow Falling and Levitation. It confirms teleports, and answers chunks and keep-alives too. It never walks, jumps, swims or climbs by itself, it moves through water as through air, and it stays put while it rides something. Blocks that slow or bounce whoever touches them, such as soul sand, honey, slime and cobwebs, do nothing more to it. The player tick still runs once, as part of the connection's own tick. The player tick and the move both run before the actions added with `beforeEachTick`.

`TestPlayers.leave` disconnects players early, `TestPlayers.finish` disconnects them and completes the test, and `TestPlayers.leaveAll` disconnects every player this module joined, including players from other tests in the same batch, so it belongs in batch hooks rather than in a test that shares its batch. `TestPlayers.setOperator` adds or removes a player from the operator list after it joined. Leaving removes the player from the operator list.

## Moving And Facing

`TestPlayerMoves.moveTo` puts a player at a position relative to the structure, stops it and works out whether it stands on the ground. It keeps the player's facing unless it is given one. `TestPlayerMoves.face` turns the player. Both turn the yaw with the structure's rotation, so a test reads the same at every rotation.

## Items

`TestPlayerItems.hold` puts items in the main hand and the off hand. `give` adds a copy of a stack to the inventory and returns whether all of it fit. When only part fits, it adds that part and returns false. `fillInventory` fills every main inventory slot with stone.

## Reading What The Player Was Sent

`ReceivedPackets` reads what the server sent the player's connection. It keeps what it read, so a test can read the same packets more than once.

| Method | What it returns |
| --- | --- |
| `all` | Every packet sent so far |
| `ofType(Class)` | The packets of one type |
| `payloads(Class)` | The custom payloads of one type |
| `chat`, `actionBar` | The texts sent to the chat or the action bar |
| `chatKeys`, `actionBarKeys`, `messageKeys` | The translation keys of those texts, including keys used inside their arguments |
| `forget` | Clears what was sent so far |
| `take` | Every packet sent so far, then clears them |

A player made with Minecraft's own mock player methods is not connected through this module, and these methods refuse it.

## Acting As The Client

`ClientActions` does what a client would do:

| Method | What it does |
| --- | --- |
| `declareChannels` | Declares networking channels after the player joined. It sends the same registration packet as Fabric's client, built with Fabric's internal `RegistrationPayload`, so a Fabric update can break it. The module's gametests check `ServerPlayNetworking.canSend` and catch that |
| `useOn(context, player, pos, side)` | Uses the main hand on a block face, as a right click does |
| `command` | Runs a command as the player, with the player's own permissions |
| `setChatVisibility` | Changes the player's chat setting |
| `confirmTeleports` | Confirms the teleport the server is waiting on, if there is one. Joining already confirms the first one |
| `watchSurroundings` | Answers the chunks the server has sent and reports the player's position, as a client standing still does. The server needs both before it shows a player the others and the creatures nearby, so without it one test player never receives what is sent to those watching another. Run it each tick with `TestPlayers.beforeEachTick` |
| `respawn` | Respawns a dead player as the respawn button does and returns the new player entity. It refuses a living player, as the game does |
| `sequenceToAcknowledge` | The block change sequence the server acknowledges on its next tick, or -1 when there is none. A client rolls back the block changes it predicted up to that sequence |

## Advancements

`TestAdvancements.hasEarned` says whether the player has an advancement, and `criteriaEarned` counts its criteria the player has earned. Both fail on an advancement id that is not loaded, so a typo cannot pass as "not earned".

## Scheduled Tasks

With the module loaded, a task scheduled for a later tick with `runAtTick`, `waitAndRun` or `runAtEveryTick` runs on that tick, and tasks due on the same tick run in the order the test scheduled them. There is nothing to call.

Minecraft keeps the tasks in a hash map and walks it while they run. When a task schedules another one, as a polling loop does, the walk can end before it reaches a task that is due, and that task runs ticks late. The module keeps the tasks in order and puts added ones at the end, so a walk reaches every task it started with.

A task that another task schedules for the current tick, or an earlier one, runs on the next tick. Give each task its own `Runnable`, since Minecraft holds one tick for each. Scheduling an object that is still waiting replaces its tick, and a task that schedules its own object again does not run again.

## What Stays In A Mod

Helpers about a mod's own content stay in that mod: its payload readers, its mobs and items, and anything named after one of its features. This module only does what every mod's gametests need.
