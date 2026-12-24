# Grapple

The `grapple` module (mod id `gb_grapple`) pulls a player to a point. It can stop them just short of the point, or lift them over the edge of a block and stand them on top. It can also spare them the fall afterwards and draw a rope while they fly.

The server moves the player. The client only draws. The mod decides what starts a pull, how fast it is and what it costs.

Mods import only from `com.grahambartley.shared.grapple.api` and `com.grahambartley.shared.grapple.client.api`. Every other package is internal and can change in any release.

## A Worked Example

This item pulls its user onto the block edge they look at, up to 24 blocks away:

```java
public final class ClimbingRopeItem extends Item {

	public static final Identifier CLIMB = Identifier.of("mymod", "climb");
	public static final double RANGE = 24.0;

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (user instanceof ServerPlayerEntity player) {
			GrappleLedge.lookedAt(player, RANGE)
				.map(ledge -> GrapplePull.onto(CLIMB, ledge, 2.0, 0.5, RANGE).sparingFall())
				.ifPresent(pull -> Grapples.start(player, pull));
		}
		return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
	}
}
```

The client entrypoint gives the pull its rope, which starts from the item in the player's hand:

```java
GrappleRopes.register(
	ClimbingRopeItem.CLIMB,
	GrappleRope.fromItem(Identifier.of("mymod", "textures/rope.png"), MyItems.CLIMBING_ROPE, new Vec3d(8.0, 8.0, 8.0)));
```

## Starting A Pull

A `GrapplePull` says where the player goes and how:

| Part | What it is |
| --- | --- |
| `id` | The mod's own name for this kind of pull. It picks the rope and tells the mod's pulls from another mod's |
| `block` | The block that holds the player. The pull ends if it is gone or replaced by another block |
| `target` | The point the player is pulled to, and where the rope ends |
| `arrival` | `SHORT_OF_TARGET` or `ONTO_LEDGE` |
| `topSpeed` | The most blocks the player moves in a tick |
| `acceleration` | How much speed the pull gains each tick, starting from this speed on the first tick |
| `range` | The most blocks from the middle of the player to the target when the pull starts |
| `sparesFall` | Whether the module spares the player one landing after the pull |

`GrapplePull.shortOf` aims at the middle of a block and `GrapplePull.onto` at a ledge. `sparingFall()` turns the fall guard on. The constructor takes any other target point.

`Grapples.start` returns false, and does nothing, if the player is dead or riding something, the target is out of range, the block cannot hold them or the ledge cannot be used. It also returns false if an `ENDED` listener stops the new pull or starts another one in its place. A player has one pull at a time, so a new pull ends the old one. `Grapples.current` returns the running pull, and `Grapples.stop` ends it if it has the given id.

Minecraft sends a velocity of at most 3.9 blocks a tick along each axis. A pull onto a ledge never goes faster than 3.9 in any direction.

## Ways To Arrive

| Arrival | What happens |
| --- | --- |
| `SHORT_OF_TARGET` | The pull ends when the middle of the player is 1.75 blocks from the target. A pull downwards goes at 0.6 blocks a tick at most |
| `ONTO_LEDGE` | The player goes up in front of an open side of the block, over its edge, and is put on top of it. A player who starts underneath is taken out to the side first |

A pull onto a ledge does no fall damage while it runs or when it arrives, however far down it goes. `sparingFall()` covers what happens after a pull that ends early.

A pull onto a ledge slows down near the end for a player with a high ping, so they do not fly past it. At a top speed of 2 and an acceleration of 0.5, 24 blocks take about this long:

| Ping | Ticks |
| --- | --- |
| None | 14 |
| 50 ms | 16 |
| 100 ms | 19 |
| 150 ms | 23 |
| 200 ms | 27 |

Minecraft does not know a player's ping for the first seconds after they join. A player with a high ping who is running or jumping when a pull starts can fly past the ledge in that time. The pull then ends as `BLOCKED` or `OUT_OF_TIME`, so a mod should give back what the pull cost on those endings.

## Finding A Ledge

`GrappleLedge.lookedAt(player, range)` returns the block edge the player looks at, if it can be used, with the point where they would stand. It works on the server and on the client, so a mod can mark the crosshair with the same check that starts the pull.

A ledge needs 2 blocks of clear space on top, with no fluid in it, and something under the player's feet, so a ladder or an open trapdoor does not count. It also needs an open side, with room for the player from the bottom of the block to 2 blocks above it. The player can look at an open side or at the top, but not at the underside. A player below the top must be out in front of an open side, not behind it. The pull goes up an open side the player is in front of, the one nearest the point they looked at. A player above the top who is in front of no open side can still use the ledge. They can look through water.

## When A Pull Ends

`GrappleEvents.ENDED` runs on the server for every pull that ends, with the player, the pull and the reason:

| `GrappleEnding` | When |
| --- | --- |
| `ARRIVED` | The player got there |
| `BLOCKED` | The player got no closer for 20 ticks, or got into a vehicle. A pull onto a ledge waits longer by the player's delay |
| `OUT_OF_TIME` | The pull took far longer than its speed and distance need |
| `TARGET_GONE` | The block was broken or replaced |
| `SNEAKED` | The player pressed sneak. Holding it since before the pull does not count |
| `DIED`, `CHANGED_DIMENSION`, `LOGGED_OUT` | The player died, changed dimension or left |
| `REPLACED` | Another pull started for the same player |
| `STOPPED` | A mod called `Grapples.stop` |

## Sparing The Fall

A pull made with `sparingFall()` spares the player one landing, however the pull ended. The next fall hurts as usual. Landing in water uses it up too.

A mod that spares the fall only for some endings leaves the flag off and calls `Grapples.spareNextLanding(player)` from its `ENDED` listener.

## The Rope

`GrappleRopes.register(pullId, rope)` draws a rope for every player with that pull, in first and third person. A player who comes into view during a pull sees the rope too. Each pull id has one rope.

| Rope | Where it starts |
| --- | --- |
| `GrappleRope.fromHand(texture, hand)` | The player's main or off hand |
| `GrappleRope.fromItem(texture, item, modelPoint)` | A point on the item's model, in model pixels from 0 to 16. It starts from the hand if the player does not hold the item |

The texture is a full path, such as `textures/rope.png`. It repeats once for each block of rope.

`GrappleRopes.draw(context, player, target, rope)` draws one for a single frame, for a mod that wants a rope without a pull. Call it from `WorldRenderEvents.AFTER_ENTITIES`.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
