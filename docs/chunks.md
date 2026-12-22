# Chunks

The `chunks` module (mod id `gb_chunks`) tells a mod whether a chunk's entities can be used yet.

## Why `isChunkLoaded` Is Not Enough

`ServerWorld.isChunkLoaded(long)` is true as soon as Minecraft has read a chunk's entity data. Entity lookups such as `getEntitiesByClass`, and Fabric's `ServerEntityEvents.ENTITY_LOAD`, only see those entities later, once Minecraft updates the chunk's tracking status on the main thread. In between, a lookup finds nothing in a chunk that really holds entities, and code that decides "this chunk is loaded, so its entities have already loaded" acts too soon.

`ChunkEntities.shown(world, chunk)` is true only once the chunk's entities are both read and shown. Use it in place of `isChunkLoaded(long)` before looking up entities in a chunk, or before deciding that a chunk's entity load events have already fired.

## Testing The Gap

`ChunkEntities.whileHidden(world, chunk, action)` hides a shown chunk's entities, runs the action and shows them again. A gametest uses it to check that code waits for the entities instead of trusting `isChunkLoaded(long)`. It refuses a chunk that is not shown, since showing that chunk afterwards would load entities the game never asked for. Showing the chunk again fires the entity unload and load events for every entity in it.

`ChunkEntitiesGameTest` in the test server proves both methods.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
