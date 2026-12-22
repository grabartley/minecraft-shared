# Chunks

The `chunks` module (mod id `gb_chunks`) tells a mod whether a chunk's entities can be used.

## Why `isChunkLoaded` Is Not Enough

`ServerWorld.isChunkLoaded(long)` is true while Minecraft holds a chunk's entities in memory. When a chunk is dropped, Minecraft hides its entities straight away: entity lookups such as `getEntitiesByClass` stop finding them and Fabric's `ServerEntityEvents.ENTITY_UNLOAD` fires. The entities are only unloaded on the next entity tick, so until then `isChunkLoaded(long)` is still true. Code that looks up entities in that window finds nothing in a chunk that really holds entities, and code that decides "this chunk is loaded, so its entities are there" is wrong.

`ChunkEntities.shown(world, chunk)` is true only while the chunk's entities are both held and shown. Use it in place of `isChunkLoaded(long)` before looking up entities in a chunk, or before deciding that a chunk's entities have already loaded.

## Testing The Gap

`ChunkEntities.whileHidden(world, chunk, action)` is for gametests only. It hides a shown chunk's entities, runs the action and shows them again, which puts the chunk in the state of one being dropped. Players in the chunk stay shown. Hiding fires the entity unload events before the action runs, and showing fires the load events afterwards.

It must run on the server thread, and the action must not change the chunk's tickets or tick the world. It refuses a chunk that is not shown, since showing that chunk afterwards would load entities the game never asked for.

`ChunkEntitiesGameTest` in the test server proves both methods.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
