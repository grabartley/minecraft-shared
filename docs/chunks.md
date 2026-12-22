# Chunks

The `chunks` module (mod id `gb_chunks`) tells a mod whether a chunk's entities can be used, and finds open ground where a mob can appear.

## Why `isChunkLoaded` Is Not Enough

`ServerWorld.isChunkLoaded(long)` is true while Minecraft holds a chunk's entities in memory. When a chunk is dropped, Minecraft hides its entities straight away: entity lookups such as `getEntitiesByClass` stop finding them and Fabric's `ServerEntityEvents.ENTITY_UNLOAD` fires. The entities are only unloaded on the next entity tick, so until then `isChunkLoaded(long)` is still true. Code that looks up entities in that window finds nothing in a chunk that really holds entities, and code that decides "this chunk is loaded, so its entities are there" is wrong.

`ChunkEntities.shown(world, chunk)` is true only while the chunk's entities are both held and shown. Use it in place of `isChunkLoaded(long)` before looking up entities in a chunk, or before deciding that a chunk's entities have already loaded.

## Testing The Gap

`ChunkEntities.whileHidden(world, chunk, action)` is for gametests only. It hides a shown chunk's entities, runs the action and shows them again, which puts the chunk in the state of one being dropped. Players in the chunk stay shown. Hiding fires the entity unload events before the action runs, and showing fires the load events afterwards.

It must run on the server thread, and the action must not change the chunk's tickets or tick the world. It refuses a chunk that is not shown, since showing that chunk afterwards would load entities the game never asked for.

`ChunkEntitiesGameTest` in the test server proves both methods.

## Finding Open Ground

`SurfaceRing` and `SurfaceSpots` find somewhere for a mob to appear at a distance from a player.

- `new SurfaceRing(nearest, farthest).column(centre, random)` picks a random column between the two distances, measured across the ground. The distance is drawn evenly, so columns sit a little closer together near the inside of the ring. A ring must be at least 1 block wide. `holds(centre, column)` tells whether a column is inside it.
- `SurfaceSpots.surface(world, column)` gives the first free block above the ground. Leaves are not ground, so it is never the top of a tree. It is empty when the chunk is not ready, and it never loads a chunk or waits for one.
- `SurfaceSpots.standing(world, column)` gives the same block, but only when a mob could stand there in the open. It is empty when the floor is not a full solid block, when the floor or the spot holds water or lava, or when the sky is not visible from there. The shade under a tree is not open sky. The Nether and the End have no sky light, so it is always empty there.

A mod adds its own rules on top, such as how many times to try, whether the mob fits, and how far to stay from a player's home. Neither call looks for powder snow, fire or a berry bush at the spot, because which of those hurt depends on the mob. Ask `EntityType.isInvalidSpawn` about the block there.

`SurfaceSpotsGameTest` in the test server proves the ground rules.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
