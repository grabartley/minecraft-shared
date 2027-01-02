# Data Files

The `datafiles` module (mod id `gb_datafiles`) reads a folder of JSON files from data packs, so a mod can keep its numbers and rules in data that a pack can change or add to.

## A Folder

`DataFolder` reads `data/<namespace>/<folder>/*.json` of every namespace and decodes each file with a codec. Make one, call `register()` once while the mod starts, and keep it:

```java
public static final DataFolder<Lamp> LAMPS =
	new DataFolder<>(Identifier.of("mymod", "mymod/lamps"), "lamp", Lamp.CODEC).register();
```

`data/somepack/mymod/lamps/street.json` is then `LAMPS.get(Identifier.of("somepack", "street"))`, and `LAMPS.all()` is every lamp by id.

- The files are read before the server makes its worlds, and again on every `/reload`. Look a value up when it is needed instead of keeping it, and allow for it being gone.
- Both methods read a map that never changes, and a reload swaps the whole map, so they are safe from any thread, such as one that generates chunks.
- A file in a higher pack replaces the one with the same id below it.
- A file with a mistake is skipped with one error in the log, and every other file still loads. If a lower pack has a good file with that id, that one is used.
- The folder is read in every namespace, so two mods that pick the same path read each other's files. Put the mod id in the path, as above, unless the name is sure to be its own.
- The files are on the server only. Send a client what it needs to show.
- `read(manager)` fills the folder from any resource manager. The game calls it for a registered folder, so a mod only needs it in its own unit tests, where a `LifecycledResourceManagerImpl` over a `DirectoryResourcePack` of its resources folder will do.

Do not use a dynamic registry for data like this. Those are not read again on `/reload`, and one file with a mistake stops the world from opening.

## Errors That Name The Field

Build the codec from `DataFields` and an error says where the mistake is:

```java
DataFields.required("light", Codec.intRange(0, 15)).forGetter(Lamp::light),
DataFields.optional("range", Codec.INT).forGetter(Lamp::range),
DataFields.optional("oil", Codec.INT, 3).forGetter(Lamp::oil)
```

```
Skipped lamp somepack:street in file/somepack: light: Value 16 outside of range [0:15]
Skipped lamp somepack:street in file/somepack: light: this field is missing
```

- A field inside a field is named with the whole path, such as `bulb: light: ...`, and fields with mistakes are each named with their own path.
- A mistake in an object as a whole, such as a broken rule between two of its fields, is named with the path of the object. It is only named once the fields in it have no mistakes.
- An entry of a list or a map is not numbered. The field that holds the list is named, and the field inside the entry when the entry is an object.
- Make every field with `DataFields`, as a mistake in a plain `fieldOf` only names the field around it, and only once the others have no mistakes.

## Reading Files Without A Folder

`DataFiles` is the reader underneath. It takes a name for the errors and somewhere to send them. Use it for files that are read by a listener of the mod's own, such as a client's resource pack files:

- `read(manager, directory, codec)` reads and decodes a folder.
- `json(manager, directory)` only parses it, and `decoded(files, codec)` decodes what it gave. Use the two when the JSON has to be looked at first. They read only the copy in the highest pack, so a broken one leaves no value, and their errors do not name the pack.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
